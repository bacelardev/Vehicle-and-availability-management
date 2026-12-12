package br.edu.ifba.controleveiculos.ui.fx.controller;

import br.edu.ifba.controleveiculos.model.PerfilUsuario;
import br.edu.ifba.controleveiculos.model.Usuario;
import br.edu.ifba.controleveiculos.service.ServicoUsuario;
import br.edu.ifba.controleveiculos.ui.fx.*;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.util.Arrays;

/**
 * Gestão de usuários (só com GERENCIAR_USUARIOS). "Remover" desativa a conta;
 * a proteção do último administrador continua no ServicoUsuario.
 */
public class UsuariosController {

    private final ServicoUsuario usuarios;
    private final Sessao sessao;
    private final TratadorErros erros;
    private final Navegacao nav;

    @FXML private TableView<Usuario> tabela;
    @FXML private TableColumn<Usuario, String> colId;
    @FXML private TableColumn<Usuario, String> colNome;
    @FXML private TableColumn<Usuario, String> colEmail;
    @FXML private TableColumn<Usuario, String> colPerfil;
    @FXML private TableColumn<Usuario, String> colSituacao;
    @FXML private TextField nome;
    @FXML private TextField email;
    @FXML private PasswordField senha;
    @FXML private ComboBox<PerfilUsuario> perfil;
    @FXML private Button botaoSalvar;
    @FXML private Button botaoRemover;
    @FXML private Label dicaSenha;
    @FXML private Label mensagem;

    public UsuariosController(ServicoUsuario usuarios, Sessao sessao, TratadorErros erros, Navegacao nav) {
        this.usuarios = usuarios;
        this.sessao = sessao;
        this.erros = erros;
        this.nav = nav;
    }

    @FXML
    private void initialize() {
        Tabelas.coluna(colId, u -> String.valueOf(u.getId()));
        Tabelas.coluna(colNome, Usuario::getNome);
        Tabelas.coluna(colEmail, Usuario::getEmail);
        Tabelas.coluna(colPerfil, u -> Formatos.rotulo(u.getPerfil()));
        Tabelas.coluna(colSituacao, u -> u.isAtivo() ? "Ativo" : "Desativado");
        perfil.getItems().setAll(PerfilUsuario.values());
        perfil.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(PerfilUsuario p) { return Formatos.rotulo(p); }
            @Override public PerfilUsuario fromString(String s) { return null; }
        });
        perfil.getSelectionModel().select(PerfilUsuario.ATENDENTE);

        var selecionado = tabela.getSelectionModel().selectedItemProperty();
        botaoSalvar.disableProperty().bind(selecionado.map(u -> !RegrasAcoes.podeAlterar(u)).orElse(true));
        botaoRemover.disableProperty().bind(selecionado
                .map(u -> !RegrasAcoes.podeRemover(u, sessao.usuario())).orElse(true));
        selecionado.addListener((obs, antigo, novo) -> preencher(novo));
        recarregar();
    }

    @FXML
    private void cadastrar() {
        mensagem.setText("");
        erros.executar(() -> {
            Usuario novo = usuarios.cadastrar(sessao.usuario(), Campos.obrigatorio(nome.getText(), "nome"),
                    Campos.obrigatorio(email.getText(), "e-mail"), Campos.obrigatorio(senha.getText(), "senha"),
                    Campos.selecionado(perfil.getValue(), "o perfil"));
            recarregar();
            limpar();
            mensagem.setText("Usuário " + novo.getNome() + " cadastrado.");
        });
    }

    @FXML
    private void salvar() {
        Usuario alvo = tabela.getSelectionModel().getSelectedItem();
        if (alvo == null) return;
        mensagem.setText("");
        PerfilUsuario perfilAnterior = alvo.getPerfil();
        boolean ok = erros.executar(() -> {
            String novaSenha = senha.getText() == null || senha.getText().isEmpty() ? null : senha.getText();
            usuarios.alterarDados(sessao.usuario(), alvo.getId(), Campos.obrigatorio(nome.getText(), "nome"),
                    Campos.obrigatorio(email.getText(), "e-mail"), novaSenha,
                    Campos.selecionado(perfil.getValue(), "o perfil"));
            recarregar();
            mensagem.setText("Dados de " + alvo.getNome() + " atualizados.");
        });
        // o próprio usuário mudou de perfil: o menu precisa ser refeito
        if (ok && alvo.getId() == sessao.usuario().getId() && alvo.getPerfil() != perfilAnterior) {
            nav.mostrarPrincipal();
        }
    }

    @FXML
    private void remover() {
        Usuario alvo = tabela.getSelectionModel().getSelectedItem();
        if (alvo == null) return;
        if (!Dialogos.confirmar("Remover usuário", "Remover (desativar) o usuário " + alvo.getNome()
                + " <" + alvo.getEmail() + ">? Ele não poderá mais entrar no sistema.")) {
            return;
        }
        erros.executar(() -> {
            usuarios.desativar(sessao.usuario(), alvo.getId());
            recarregar();
            mensagem.setText("Usuário " + alvo.getNome() + " desativado.");
        });
    }

    @FXML
    private void limpar() {
        tabela.getSelectionModel().clearSelection();
        nome.clear();
        email.clear();
        senha.clear();
        perfil.getSelectionModel().select(PerfilUsuario.ATENDENTE);
    }

    private void preencher(Usuario u) {
        if (u == null) {
            dicaSenha.setText("Senha (mínimo 6 caracteres)");
            return;
        }
        nome.setText(u.getNome());
        email.setText(u.getEmail());
        senha.clear();
        perfil.getSelectionModel().select(u.getPerfil());
        dicaSenha.setText("Nova senha (deixe em branco para manter)");
    }

    private void recarregar() {
        tabela.setItems(Tabelas.itens(Arrays.asList(usuarios.listarTodos(sessao.usuario()))));
    }
}
