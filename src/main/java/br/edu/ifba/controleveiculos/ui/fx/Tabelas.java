package br.edu.ifba.controleveiculos.ui.fx;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.function.Function;

/** Atalhos para preencher TableViews a partir dos objetos do model. */
public final class Tabelas {

    private Tabelas() { }

    public static <T> void coluna(TableColumn<T, String> coluna, Function<T, String> valor) {
        coluna.setCellValueFactory(c -> new ReadOnlyStringWrapper(valor.apply(c.getValue())));
    }

    /** Copia qualquer Iterable (inclusive as estruturas do projeto) para uma lista observável. */
    public static <T> ObservableList<T> itens(Iterable<T> origem) {
        ObservableList<T> lista = FXCollections.observableArrayList();
        origem.forEach(lista::add);
        return lista;
    }

    public static void vazia(TableView<?> tabela, String texto) {
        tabela.setPlaceholder(new Label(texto));
    }
}
