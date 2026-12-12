package br.edu.ifba.controleveiculos.ui.fx;

import javafx.scene.control.*;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;

import java.util.Optional;

/** Diálogos padronizados: estilo do app e Esc sempre fecha. */
public final class Dialogos {

    public static final ButtonType CONFIRMAR = new ButtonType("Confirmar", ButtonData.OK_DONE);
    public static final ButtonType CANCELAR = new ButtonType("Cancelar", ButtonData.CANCEL_CLOSE);

    private Dialogos() { }

    /** Aplica o CSS e faz Esc acionar o botão de cancelar (ou o único botão). */
    public static void preparar(Dialog<?> dialogo) {
        DialogPane painel = dialogo.getDialogPane();
        painel.getStylesheets().add(Navegacao.recurso("estilo.css"));
        painel.addEventFilter(KeyEvent.KEY_PRESSED, evento -> {
            if (evento.getCode() != KeyCode.ESCAPE) return;
            ButtonType fuga = painel.getButtonTypes().stream()
                    .filter(t -> t.getButtonData().isCancelButton())
                    .findFirst()
                    .orElse(painel.getButtonTypes().isEmpty() ? null : painel.getButtonTypes().get(0));
            if (fuga != null && painel.lookupButton(fuga) instanceof Button botao) {
                botao.fire();
                evento.consume();
            }
        });
    }

    /** Confirmação para ações destrutivas; só devolve true se o usuário clicar em Confirmar. */
    public static boolean confirmar(String titulo, String texto) {
        Alert alerta = new Alert(AlertType.CONFIRMATION, texto, CONFIRMAR, CANCELAR);
        alerta.setTitle(titulo);
        alerta.setHeaderText(titulo);
        preparar(alerta);
        Button confirmar = (Button) alerta.getDialogPane().lookupButton(CONFIRMAR);
        confirmar.getStyleClass().add("botao-perigo");
        confirmar.setDefaultButton(false);
        ((Button) alerta.getDialogPane().lookupButton(CANCELAR)).setDefaultButton(true);
        return alerta.showAndWait().filter(CONFIRMAR::equals).isPresent();
    }

    public static void informar(String titulo, String texto) {
        Alert alerta = new Alert(AlertType.INFORMATION, texto, ButtonType.OK);
        alerta.setTitle(titulo);
        alerta.setHeaderText(titulo);
        preparar(alerta);
        alerta.showAndWait();
    }

    /** Pede nome e descrição de uma nova categoria; vazio se cancelado. */
    public static Optional<String[]> pedirCategoria() {
        Dialog<String[]> dialogo = new Dialog<>();
        dialogo.setTitle("Nova categoria");
        dialogo.setHeaderText("Nova categoria de veículo");
        ButtonType criar = new ButtonType("Criar", ButtonData.OK_DONE);
        dialogo.getDialogPane().getButtonTypes().addAll(criar, CANCELAR);
        TextField nome = new TextField();
        nome.setId("categoriaNome");
        nome.setPromptText("Ex.: SUV");
        TextField descricao = new TextField();
        descricao.setId("categoriaDescricao");
        GridPane grade = new GridPane();
        grade.setHgap(8);
        grade.setVgap(8);
        grade.addRow(0, new Label("Nome"), nome);
        grade.addRow(1, new Label("Descrição"), descricao);
        dialogo.getDialogPane().setContent(grade);
        dialogo.setResultConverter(b -> b == criar ? new String[]{nome.getText(), descricao.getText()} : null);
        preparar(dialogo);
        nome.requestFocus();
        return dialogo.showAndWait();
    }
}
