package br.edu.ifba.controleveiculos.ui.fx;

import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.layout.HBox;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/** DatePicker (dd/MM/yyyy) + Spinner de hora cheia. Usável direto no FXML. */
public class CampoDataHora extends HBox {

    private final DatePicker data = new DatePicker();
    private final Spinner<Integer> hora = new Spinner<>(0, 23, 9);
    private String rotulo = "data";

    public CampoDataHora() {
        super(6);
        getStyleClass().add("campo-data-hora");
        data.setPromptText("dd/mm/aaaa");
        data.setConverter(new StringConverter<>() {
            @Override public String toString(LocalDate valor) {
                return valor == null ? "" : Formatos.DATA.format(valor);
            }
            @Override public LocalDate fromString(String texto) {
                if (texto == null || texto.isBlank()) return null;
                try {
                    return LocalDate.parse(texto.trim(), Formatos.DATA);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        });
        data.setPrefWidth(140);
        hora.setEditable(true);
        hora.setPrefWidth(75);
        getChildren().addAll(data, hora, new Label("h"));
    }

    /** Nome do campo usado nas mensagens de validação (ex.: "início"). */
    public String getRotulo() { return rotulo; }

    public void setRotulo(String rotulo) { this.rotulo = rotulo; }

    /** Data e hora informadas; {@link IllegalArgumentException} se incompletas. */
    public LocalDateTime getValor() {
        hora.increment(0); // confirma o texto digitado no Spinner
        return Campos.dataHora(data.getValue(), hora.getValue(), rotulo);
    }

    public void setValor(LocalDateTime valor) {
        data.setValue(valor == null ? null : valor.toLocalDate());
        hora.getValueFactory().setValue(valor == null ? 9 : valor.getHour());
    }

    public DatePicker getData() { return data; }

    public Spinner<Integer> getHora() { return hora; }
}
