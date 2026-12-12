package br.edu.ifba.controleveiculos.ui.fx.controller;

import br.edu.ifba.controleveiculos.model.Usuario;
import br.edu.ifba.controleveiculos.service.ServicoUsuario;
import br.edu.ifba.controleveiculos.ui.fx.ControleTentativas;
import br.edu.ifba.controleveiculos.ui.fx.Dialogos;
import br.edu.ifba.controleveiculos.ui.fx.Navegacao;
import br.edu.ifba.controleveiculos.ui.fx.Sessao;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** Login com 3 tentativas, como o MenuLogin do console. Enter confirma (botão padrão). */
public class LoginController {

    private final ServicoUsuario usuarios;
    private final Sessao sessao;
    private final Navegacao nav;
    private final ControleTentativas tentativas = new ControleTentativas(ControleTentativas.MAXIMO_PADRAO);

    @FXML private TextField email;
    @FXML private PasswordField senha;
    @FXML private Button botaoEntrar;
    @FXML private Label mensagem;

    public LoginController(ServicoUsuario usuarios, Sessao sessao, Navegacao nav) {
        this.usuarios = usuarios;
        this.sessao = sessao;
        this.nav = nav;
    }

    @FXML
    private void initialize() {
        Platform.runLater(email::requestFocus);
    }

    /** Mensagem informativa (ex.: administrador criado). */
    public void avisar(String texto) {
        mensagem.getStyleClass().setAll("label", "mensagem-sucesso");
        mensagem.setText(texto);
    }

    @FXML
    private void entrar() {
        mensagem.getStyleClass().setAll("label", "mensagem-erro");
        if (email.getText().isBlank() || senha.getText().isEmpty()) {
            mensagem.setText("Informe e-mail e senha.");
            return;
        }
        Usuario usuario = usuarios.autenticar(email.getText(), senha.getText());
        if (usuario != null) {
            sessao.entrar(usuario);
            nav.mostrarPrincipal();
            return;
        }
        senha.clear();
        boolean esgotadas = tentativas.registrarFalha();
        mensagem.setText(tentativas.mensagemFalha());
        if (esgotadas) {
            email.setDisable(true);
            senha.setDisable(true);
            botaoEntrar.setDisable(true);
            Dialogos.informar("Acesso bloqueado", tentativas.mensagemFalha());
            nav.encerrar();
        }
    }
}
