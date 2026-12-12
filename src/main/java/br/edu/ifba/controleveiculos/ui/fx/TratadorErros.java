package br.edu.ifba.controleveiculos.ui.fx;

import br.edu.ifba.controleveiculos.ui.fx.ClassificadorErros.Mensagem;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Ponto único de tratamento de erros da GUI: executa a ação e, se ela falhar,
 * mostra um Alert com a mensagem traduzida por {@link ClassificadorErros}.
 * Nenhuma exceção escapa nem fecha a janela.
 */
public final class TratadorErros {

    private final Consumer<Mensagem> exibidor;

    public TratadorErros() {
        this(TratadorErros::mostrarAlerta);
    }

    /** Permite trocar o Alert por outro destino (usado nos testes). */
    public TratadorErros(Consumer<Mensagem> exibidor) {
        this.exibidor = Objects.requireNonNull(exibidor);
    }

    /** Executa a ação; devolve {@code true} se terminou sem exceção. */
    public boolean executar(Runnable acao) {
        try {
            acao.run();
            return true;
        } catch (RuntimeException e) {
            exibir(e);
            return false;
        }
    }

    public void exibir(Throwable erro) {
        Mensagem m = ClassificadorErros.classificar(erro);
        if (m.tipo() == ClassificadorErros.Tipo.ERRO_INESPERADO) {
            erro.printStackTrace(); // detalhe técnico só no terminal
        }
        try {
            exibidor.accept(m);
        } catch (RuntimeException falhaAoExibir) {
            System.err.println("Falha ao exibir erro: " + m.texto());
        }
    }

    /** Última barreira: exceções não tratadas viram Alert (fora do pulso de layout). */
    public void instalarComoPadrao() {
        Thread.setDefaultUncaughtExceptionHandler((thread, erro) -> {
            if (Platform.isFxApplicationThread() || thread.getName().startsWith("JavaFX")) {
                Platform.runLater(() -> exibir(erro));
            } else {
                erro.printStackTrace();
            }
        });
    }

    static AlertType tipoAlerta(ClassificadorErros.Tipo tipo) {
        return switch (tipo) {
            case AVISO -> AlertType.WARNING;
            case VALIDACAO, PERMISSAO, ERRO_INESPERADO -> AlertType.ERROR;
        };
    }

    private static void mostrarAlerta(Mensagem m) {
        Alert alerta = new Alert(tipoAlerta(m.tipo()));
        alerta.setTitle(m.titulo());
        alerta.setHeaderText(m.titulo());
        alerta.setContentText(m.texto());
        Dialogos.preparar(alerta);
        alerta.showAndWait();
    }
}
