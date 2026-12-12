package br.edu.ifba.controleveiculos.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Validações da camada model (RELATORIO_EXCECOES.md). */
class ModelValidacaoTest {

    // C1
    @Test void historicoCompletoNaoLancaClassCast() {
        HistoricoAluguel h = new HistoricoAluguel();
        assertDoesNotThrow(h::listarMaisRecentesPrimeiro);
        assertDoesNotThrow(h::listarTodos);
    }
}
