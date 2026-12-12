package br.edu.ifba.controleveiculos.ui;

import br.edu.ifba.controleveiculos.service.RegraNegocioException;
import org.junit.jupiter.api.Test;

import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

/** Entrada do console e tratamento centralizado (RELATORIO_EXCECOES.md #27, #28, C2). */
class UiEntradaTest {

    private static void digitar(String linhas) {
        Entrada.configurar(new Scanner(linhas));
    }

    // #27
    @Test void lerPrioridadeInvalidaLanca() {
        digitar("9\n");
        assertThrows(IllegalArgumentException.class, TelaManutencao::lerPrioridade);
    }

    @Test void lerTipoInvalidoLanca() {
        digitar("9\n");
        assertThrows(IllegalArgumentException.class, TelaManutencao::lerTipo);
    }

    // #28
    @Test void decimalRejeitaNaN() {
        digitar("NaN\nInfinity\n10\n");
        assertEquals(10.0, Entrada.decimal("Valor: "));
    }

    // C2
    @Test void executarProtegidoNaoPropagaExcecao() {
        assertDoesNotThrow(() -> ConsoleMenu.executarProtegido(() -> { throw new RegraNegocioException("x"); }));
        assertDoesNotThrow(() -> ConsoleMenu.executarProtegido(() -> { throw new IllegalStateException("x"); }));
        assertDoesNotThrow(() -> ConsoleMenu.executarProtegido(() -> { throw new SecurityException("x"); }));
        assertDoesNotThrow(() -> ConsoleMenu.executarProtegido(() -> { throw new NullPointerException("x"); }));
    }

    // C3 / A2: fim da entrada vira exceção própria, sem System.exit
    @Test void entradaEncerradaLancaExcecao() {
        digitar("");
        assertThrows(EntradaEncerradaException.class, () -> Entrada.texto("x"));
    }

    @Test void entradaEncerradaNoMeioDeInteiroNaoEntraEmLaco() {
        digitar("abc\n");
        assertThrows(EntradaEncerradaException.class, () -> Entrada.inteiro("Opção: "));
    }

    @Test void executarProtegidoNaoCapturaEntradaEncerrada() {
        assertThrows(EntradaEncerradaException.class,
                () -> ConsoleMenu.executarProtegido(() -> { throw new EntradaEncerradaException(); }));
    }
}
