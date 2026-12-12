package br.edu.ifba.controleveiculos.ui.fx.controller;

import br.edu.ifba.controleveiculos.model.Usuario;
import br.edu.ifba.controleveiculos.ui.fx.*;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Layout principal: menu lateral por perfil, barra superior com usuário e "Sair", conteúdo central. */
public class PrincipalController {

    private final Sessao sessao;
    private final TratadorErros erros;
    private final Navegacao nav;
    private final ToggleGroup grupo = new ToggleGroup();
    private final Map<Tela, ToggleButton> botoes = new EnumMap<>(Tela.class);

    @FXML private Label usuarioLogado;
    @FXML private VBox menu;
    @FXML private StackPane conteudo;

    public PrincipalController(Sessao sessao, TratadorErros erros, Navegacao nav) {
        this.sessao = sessao;
        this.erros = erros;
        this.nav = nav;
    }

    @FXML
    private void initialize() {
        Usuario u = sessao.usuario();
        usuarioLogado.setText(u.getNome() + "  ·  " + Formatos.rotulo(u.getPerfil()));
        List<Tela> telas = PermissoesUi.telasVisiveis(u);
        for (Tela tela : telas) {
            ToggleButton botao = new ToggleButton(tela.titulo());
            botao.setId("menu-" + tela.name().toLowerCase(Locale.ROOT));
            botao.getStyleClass().add("item-menu");
            botao.setToggleGroup(grupo);
            botao.setMaxWidth(Double.MAX_VALUE);
            botao.setOnAction(e -> abrir(tela));
            botoes.put(tela, botao);
            menu.getChildren().add(botao);
        }
        if (!telas.isEmpty()) abrir(telas.get(0));
    }

    /** Abre a tela no centro; perfis sem permissão recebem "Sem permissão". */
    public void abrir(Tela tela) {
        ToggleButton botao = botoes.get(tela);
        if (botao != null) botao.setSelected(true);
        erros.executar(() -> {
            if (!PermissoesUi.podeVer(sessao.usuario(), tela)) {
                throw new SecurityException("Seu perfil não tem acesso à tela " + tela.titulo() + ".");
            }
            conteudo.getChildren().setAll(nav.carregar(tela.fxml()).raiz());
        });
    }

    @FXML
    private void sair() {
        nav.sair();
    }
}
