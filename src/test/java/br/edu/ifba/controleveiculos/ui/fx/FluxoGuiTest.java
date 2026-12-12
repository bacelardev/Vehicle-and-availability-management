package br.edu.ifba.controleveiculos.ui.fx;

import br.edu.ifba.controleveiculos.Composicao;
import br.edu.ifba.controleveiculos.model.PerfilUsuario;
import br.edu.ifba.controleveiculos.model.Usuario;
import br.edu.ifba.controleveiculos.model.Veiculo;
import br.edu.ifba.controleveiculos.ui.fx.ClassificadorErros.Mensagem;
import br.edu.ifba.controleveiculos.ui.fx.ClassificadorErros.Tipo;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Fluxo real na GUI, em modo headless (TestFX + Monocle): login → cadastrar
 * veículo → consultar disponibilidade. Os Alerts de erro são trocados por uma
 * lista para que o teste possa verificar as mensagens sem janelas modais.
 */
@ExtendWith(ApplicationExtension.class)
class FluxoGuiTest {

    private final List<Mensagem> erros = new ArrayList<>();
    private Stage palco;

    @Start
    void iniciar(Stage palco) {
        this.palco = palco;
        Composicao servicos = new Composicao();
        Usuario admin = servicos.usuarios().cadastrarAdministradorInicial("Admin", "admin@example.test", "senha-segura");
        servicos.usuarios().cadastrar(admin, "Atendente", "atendente@example.test", "senha-segura",
                PerfilUsuario.ATENDENTE);
        AppFX.montar(palco, servicos, new TratadorErros(erros::add));
        palco.show();
    }

    private void entrar(FxRobot robo, String email) {
        robo.clickOn("#email").write(email, 0);
        robo.clickOn("#senha").write("senha-segura", 0);
        robo.type(KeyCode.ENTER); // Enter confirma o login
    }

    private static <T extends Node> T no(FxRobot robo, String seletor) {
        return robo.lookup(seletor).query();
    }

    @Test
    void loginCadastroDeVeiculoEConsultaDeDisponibilidade(FxRobot robo) {
        assertEquals(AppFX.TITULO, palco.getTitle());
        entrar(robo, "admin@example.test");
        assertTrue(robo.lookup("#botaoSair").tryQuery().isPresent(), "deveria estar na tela principal");

        robo.clickOn("#menu-veiculos");
        robo.clickOn("#placa").write("ABC1D23", 0);
        robo.clickOn("#marca").write("Fiat", 0);
        robo.clickOn("#modelo").write("Argo", 0);
        robo.clickOn("#ano").write("2024", 0);
        robo.clickOn("#capacidade").write("5", 0);
        robo.clickOn("#diaria").write("150,50", 0);
        robo.clickOn("#km").write("1000", 0);
        robo.clickOn("#botaoCadastrar");

        TableView<Veiculo> frota = no(robo, "#tabela");
        assertEquals(1, frota.getItems().size());
        Veiculo v = frota.getItems().get(0);
        assertEquals("ABC1D23", v.getPlaca());
        assertEquals(150.5, v.getValorDiaria());
        assertTrue(((Label) no(robo, "#mensagem")).getText().contains("ABC1D23"));

        robo.clickOn("#botaoSair");
        entrar(robo, "atendente@example.test");
        robo.clickOn("#menu-disponibilidade");
        CampoDataHora inicio = no(robo, "#inicio");
        CampoDataHora fim = no(robo, "#fim");
        LocalDateTime amanha = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0);
        robo.interact(() -> {
            inicio.setValor(amanha);
            fim.setValor(amanha.plusDays(2));
        });
        robo.clickOn("#botaoConsultar");

        TableView<Veiculo> livres = no(robo, "#tabela");
        assertEquals(List.of("ABC1D23"), livres.getItems().stream().map(Veiculo::getPlaca).toList());
        assertTrue(erros.isEmpty(), () -> "Erros inesperados: " + erros);
    }

    @Test
    void erroDeRegraViraMensagemENaoFechaAJanela(FxRobot robo) {
        entrar(robo, "admin@example.test");
        robo.clickOn("#menu-veiculos");
        robo.clickOn("#placa").write("placa errada", 0);
        robo.clickOn("#marca").write("Fiat", 0);
        robo.clickOn("#modelo").write("Argo", 0);
        robo.clickOn("#ano").write("2024", 0);
        robo.clickOn("#capacidade").write("5", 0);
        robo.clickOn("#diaria").write("100", 0);
        robo.clickOn("#km").write("0", 0);
        robo.clickOn("#botaoCadastrar");
        robo.clickOn("#ano").eraseText(4).write("dois mil", 0);
        robo.clickOn("#botaoCadastrar");

        assertEquals(List.of(Tipo.AVISO, Tipo.VALIDACAO), erros.stream().map(Mensagem::tipo).toList());
        assertTrue(erros.get(0).texto().contains("Placa inválida"));
        assertTrue(erros.get(1).texto().contains("ano"));
        assertTrue(palco.isShowing());
        assertTrue(((TableView<?>) no(robo, "#tabela")).getItems().isEmpty());
    }

    @Test
    void atendenteNaoVeUsuariosNemCadastroDeVeiculo(FxRobot robo) {
        entrar(robo, "atendente@example.test");
        assertTrue(robo.lookup("#menu-usuarios").tryQuery().isEmpty());
        assertTrue(robo.lookup("#menu-manutencao").tryQuery().isEmpty());
        robo.clickOn("#menu-veiculos");
        assertFalse(no(robo, "#formulario").isVisible());
        assertFalse(no(robo, "#botaoRemover").isVisible());
    }

    @Test
    void administradorNaoVeTelasDeAtendimento(FxRobot robo) {
        entrar(robo, "admin@example.test");
        for (String item : List.of("#menu-dashboard", "#menu-veiculos", "#menu-manutencao", "#menu-usuarios")) {
            assertTrue(robo.lookup(item).tryQuery().isPresent(), item);
        }
        assertTrue(robo.lookup("#menu-reservas").tryQuery().isEmpty());
    }

    @Test
    void senhaErradaContaTentativas(FxRobot robo) {
        robo.clickOn("#email").write("admin@example.test", 0);
        robo.clickOn("#senha").write("errada", 0);
        robo.clickOn("#botaoEntrar");
        assertTrue(((Label) no(robo, "#mensagem")).getText().contains("1/3"));
        robo.clickOn("#senha").write("errada", 0);
        robo.type(KeyCode.ENTER);
        assertTrue(((Label) no(robo, "#mensagem")).getText().contains("2/3"));
        robo.clickOn("#senha").write("senha-segura", 0);
        robo.type(KeyCode.ENTER);
        WaitForAsyncUtils.waitForFxEvents();
        assertTrue(robo.lookup("#botaoSair").tryQuery().isPresent());
    }
}
