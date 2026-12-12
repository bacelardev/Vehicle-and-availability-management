package br.edu.ifba.controleveiculos.structures;

import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

/** Estruturas de dados (RELATORIO_EXCECOES.md #29–#32). */
class EstruturasTest {

    // #29
    @Test void filaVaziaLanca() {
        Fila<String> f = new Fila<>();
        assertThrows(NoSuchElementException.class, f::desenfileirar);
        assertThrows(NoSuchElementException.class, f::consultarFrente);
    }

    @Test void filaRejeitaNull() {
        assertThrows(NullPointerException.class, () -> new Fila<String>().enfileirar(null));
        assertThrows(NullPointerException.class, () -> new FilaPrioridade<String>().enfileirar(null, 1));
    }

    // #30
    @Test void filaPrioridadeVaziaLanca() {
        FilaPrioridade<String> f = new FilaPrioridade<>();
        assertThrows(NoSuchElementException.class, f::desenfileirar);
        assertThrows(NoSuchElementException.class, f::consultarFrente);
    }

    // #31
    @Test void listaRejeitaNull() {
        Lista<String> l = new Lista<>();
        assertThrows(NullPointerException.class, () -> l.adicionar(null));
        assertThrows(NullPointerException.class, () -> l.inserir(0, null));
        assertThrows(NullPointerException.class, () -> l.remover((String) null));
        assertTrue(l.vazia());
    }

    // #32
    @Test void listaUsuariosRejeitaNull() {
        ListaUsuarios l = new ListaUsuarios(2);
        assertThrows(NullPointerException.class, () -> l.anexar(null));
        assertEquals(0, l.quantidade());
    }
}
