package br.edu.ifba.controleveiculos.ui.fx;

import br.edu.ifba.controleveiculos.Composicao;
import br.edu.ifba.controleveiculos.ui.fx.controller.LoginController;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.Objects;

/** Troca as telas da janela principal e carrega FXMLs com a {@link FabricaControllers}. */
public final class Navegacao {

    /** Resultado do carregamento de um FXML. */
    public record Carregado<C>(Parent raiz, C controller) { }

    private final Stage palco;
    private final Sessao sessao;
    private final Composicao servicos;
    private final FabricaControllers fabrica;

    public Navegacao(Stage palco, Composicao servicos, Sessao sessao, TratadorErros erros) {
        this.palco = Objects.requireNonNull(palco);
        this.servicos = Objects.requireNonNull(servicos);
        this.sessao = Objects.requireNonNull(sessao);
        this.fabrica = new FabricaControllers(servicos, sessao, Objects.requireNonNull(erros), this);
    }

    /** Cena única da aplicação, já com o CSS. */
    public Scene criarCena(double largura, double altura) {
        Scene cena = new Scene(new StackPane(), largura, altura);
        cena.getStylesheets().add(recurso("estilo.css"));
        return cena;
    }

    /** Primeira tela: configuração do administrador se não houver usuários, senão login. */
    public void iniciar() {
        if (servicos.usuarios().possuiUsuarios()) mostrarLogin(null);
        else mostrarConfiguracaoInicial();
    }

    public void mostrarLogin(String aviso) {
        Carregado<LoginController> tela = carregar("login.fxml");
        if (aviso != null) tela.controller().avisar(aviso);
        exibir(tela.raiz());
    }

    public void mostrarConfiguracaoInicial() {
        exibir(carregar("configuracao-inicial.fxml").raiz());
    }

    public void mostrarPrincipal() {
        exibir(carregar("principal.fxml").raiz());
    }

    public void sair() {
        sessao.sair();
        mostrarLogin(null);
    }

    public void encerrar() {
        palco.close();
    }

    public <C> Carregado<C> carregar(String fxml) {
        FXMLLoader loader = new FXMLLoader(url(fxml));
        loader.setControllerFactory(fabrica);
        try {
            Parent raiz = loader.load();
            return new Carregado<>(raiz, loader.getController());
        } catch (IOException e) {
            throw new UncheckedIOException("Falha ao carregar a tela " + fxml, e);
        }
    }

    private void exibir(Parent raiz) {
        palco.getScene().setRoot(raiz);
    }

    /** URL externa de um recurso em {@code /br/edu/ifba/controleveiculos/ui/fx/}. */
    public static String recurso(String nome) {
        return url(nome).toExternalForm();
    }

    private static URL url(String nome) {
        URL url = Navegacao.class.getResource(nome);
        if (url == null) throw new IllegalStateException("Recurso não encontrado: " + nome);
        return url;
    }
}
