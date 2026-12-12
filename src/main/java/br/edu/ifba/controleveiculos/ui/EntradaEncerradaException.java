package br.edu.ifba.controleveiculos.ui;

/**
 * A entrada do console acabou (Ctrl+Z/Ctrl+D ou stdin fechado) — C3.
 * <p>
 * Só deve ser tratada no ponto de entrada da aplicação ({@code App.main});
 * o tratamento centralizado do {@link ConsoleMenu} a repassa, para não
 * entrar em laço tentando ler de uma entrada encerrada.
 */
public class EntradaEncerradaException extends RuntimeException {

    public EntradaEncerradaException() {
        super("A entrada do console foi encerrada.");
    }

    public EntradaEncerradaException(Throwable causa) {
        super("A entrada do console foi encerrada.", causa);
    }
}
