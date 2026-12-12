package br.edu.ifba.controleveiculos.ui.fx.controller;

import br.edu.ifba.controleveiculos.service.ServicoUsuario;
import br.edu.ifba.controleveiculos.ui.fx.Campos;
import br.edu.ifba.controleveiculos.ui.fx.Navegacao;
import br.edu.ifba.controleveiculos.ui.fx.TratadorErros;
import javafx.fxml.FXML;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/** Primeiro uso: cria o administrador inicial (ServicoUsuario.cadastrarAdministradorInicial). */
public class ConfiguracaoInicialController {

    private final ServicoUsuario usuarios;
    private final TratadorErros erros;
    private final Navegacao nav;

    @FXML private TextField nome;
    @FXML private TextField email;
    @FXML private PasswordField senha;
    @FXML private PasswordField confirmacao;

    public ConfiguracaoInicialController(ServicoUsuario usuarios, TratadorErros erros, Navegacao nav) {
        this.usuarios = usuarios;
        this.erros = erros;
        this.nav = nav;
    }

    @FXML
    private void criar() {
        boolean criado = erros.executar(() -> {
            Campos.obrigatorio(nome.getText(), "nome");
            Campos.obrigatorio(email.getText(), "e-mail");
            Campos.obrigatorio(senha.getText(), "senha");
            if (!senha.getText().equals(confirmacao.getText())) {
                throw new IllegalArgumentException("A confirmação não confere com a senha.");
            }
            usuarios.cadastrarAdministradorInicial(nome.getText(), email.getText(), senha.getText());
        });
        if (criado) nav.mostrarLogin("Administrador criado. Entre com o e-mail e a senha cadastrados.");
    }

    @FXML
    private void cancelar() {
        nav.encerrar();
    }
}
