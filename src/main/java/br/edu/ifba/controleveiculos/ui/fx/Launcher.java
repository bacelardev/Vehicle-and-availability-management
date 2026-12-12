package br.edu.ifba.controleveiculos.ui.fx;

import javafx.application.Application;

/**
 * Ponto de entrada da GUI fora do Maven (IDE ou {@code java -cp}). Uma classe
 * separada evita o erro "JavaFX runtime components are missing" quando o
 * JavaFX está no classpath (projeto não modular).
 */
public final class Launcher {

    private Launcher() { }

    public static void main(String[] args) {
        Application.launch(AppFX.class, args);
    }
}
