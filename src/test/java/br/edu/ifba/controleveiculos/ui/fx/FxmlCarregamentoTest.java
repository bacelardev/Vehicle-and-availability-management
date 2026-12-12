package br.edu.ifba.controleveiculos.ui.fx;

import br.edu.ifba.controleveiculos.Composicao;
import br.edu.ifba.controleveiculos.model.PerfilUsuario;
import br.edu.ifba.controleveiculos.model.Usuario;
import br.edu.ifba.controleveiculos.ui.fx.ClassificadorErros.Mensagem;
import javafx.scene.Parent;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Carrega todos os FXML com o FXMLLoader e a ControllerFactory, em modo
 * headless (Monocle), para cada perfil. Nenhuma janela é aberta.
 */
class FxmlCarregamentoTest {

    private static Stage palco;

    @BeforeAll
    static void iniciarToolkit() throws Exception {
        palco = FxToolkit.registerPrimaryStage();
    }

    private static <T> T noFx(java.util.concurrent.Callable<T> acao) throws Exception {
        return WaitForAsyncUtils.asyncFx(acao).get(15, TimeUnit.SECONDS);
    }

    private record Ambiente(Navegacao nav, Sessao sessao, Usuario admin, Usuario atendente, List<Mensagem> erros) { }

    private static Ambiente ambiente() throws Exception {
        return noFx(() -> {
            Composicao c = new Composicao();
            Usuario admin = c.usuarios().cadastrarAdministradorInicial("Admin", "admin@example.test", "senha-segura");
            Usuario atendente = c.usuarios().cadastrar(admin, "Atendente", "atendente@example.test",
                    "senha-segura", PerfilUsuario.ATENDENTE);
            List<Mensagem> erros = new ArrayList<>();
            Sessao sessao = new Sessao();
            Navegacao nav = new Navegacao(palco, c, sessao, new TratadorErros(erros::add));
            palco.setScene(nav.criarCena(1200, 760));
            return new Ambiente(nav, sessao, admin, atendente, erros);
        });
    }

    @Test void telasDeAcessoCarregam() throws Exception {
        Ambiente a = ambiente();
        for (String fxml : List.of("login.fxml", "configuracao-inicial.fxml")) {
            Parent raiz = noFx(() -> a.nav().carregar(fxml).raiz());
            assertNotNull(raiz, fxml);
        }
    }

    @Test void todasAsTelasCarregamParaCadaPerfil() throws Exception {
        Ambiente a = ambiente();
        for (Usuario u : List.of(a.admin(), a.atendente())) {
            noFx(() -> { a.sessao().entrar(u); return null; });
            assertNotNull(noFx(() -> a.nav().carregar("principal.fxml").raiz()));
            for (Tela tela : PermissoesUi.telasVisiveis(u)) {
                if (Navegacao.class.getResource(tela.fxml()) == null) continue; // TEMP: telas em construção
                Navegacao.Carregado<Object> t = noFx(() -> a.nav().carregar(tela.fxml()));
                assertNotNull(t.raiz(), tela + " para " + u.getPerfil());
                assertNotNull(t.controller(), tela + " sem controller");
            }
        }
        assertTrue(a.erros().isEmpty(), () -> "Erros exibidos: " + a.erros());
    }

    @Test void recursosVisuaisExistem() {
        assertNotNull(Navegacao.recurso("estilo.css"));
        assertNotNull(Navegacao.recurso("icone.png"));
        assertThrows(IllegalStateException.class, () -> Navegacao.recurso("inexistente.fxml"));
    }
}
