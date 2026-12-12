package br.edu.ifba.controleveiculos.ui.fx;

import br.edu.ifba.controleveiculos.Composicao;
import javafx.application.Application;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.util.Locale;

/** Aplicação JavaFX. Para executar fora do Maven, use {@link Launcher}. */
public class AppFX extends Application {

    public static final String TITULO = "Controle de Veículos e Disponibilidade";
    public static final double LARGURA_MINIMA = 1000;
    public static final double ALTURA_MINIMA = 660;

    @Override
    public void start(Stage palco) {
        Locale.setDefault(Formatos.PT_BR);
        TratadorErros erros = new TratadorErros();
        erros.instalarComoPadrao();
        montar(palco, new Composicao(), erros);
        palco.show();
    }

    /** Configura a janela e abre a primeira tela. Separado de {@link #start} para os testes. */
    public static Navegacao montar(Stage palco, Composicao servicos, TratadorErros erros) {
        Navegacao nav = new Navegacao(palco, servicos, new Sessao(), erros);
        palco.setTitle(TITULO);
        palco.getIcons().add(new Image(Navegacao.recurso("icone.png")));
        palco.setMinWidth(LARGURA_MINIMA);
        palco.setMinHeight(ALTURA_MINIMA);
        palco.setScene(nav.criarCena(1200, 760));
        nav.iniciar();
        return nav;
    }
}
