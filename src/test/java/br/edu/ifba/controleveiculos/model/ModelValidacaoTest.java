package br.edu.ifba.controleveiculos.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** Validações da camada model (RELATORIO_EXCECOES.md). */
class ModelValidacaoTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 11, 12, 0);
    private static final String CPF = "52998224725";

    private static Aluguel aluguel() {
        return new Aluguel(1, "ABC1234", CPF, null, AGORA, 1000, AGORA.plusDays(1));
    }

    private static Veiculo veiculo() {
        return new Veiculo(1, "ABC1234", "Marca", "Modelo", 2024, 100,
                new Categoria(1, "Sedan", ""), 5, 1000);
    }

    // C1
    @Test void historicoCompletoNaoLancaClassCast() {
        HistoricoAluguel h = new HistoricoAluguel();
        assertDoesNotThrow(h::listarMaisRecentesPrimeiro);
        assertDoesNotThrow(h::listarTodos);
    }

    // #7
    @Test void aluguelNaoFinalizaDuasVezes() {
        Aluguel a = aluguel();
        a.finalizar(AGORA.plusHours(2), 1100, null);
        assertThrows(IllegalStateException.class, () -> a.finalizar(AGORA.plusHours(3), 1200, null));
    }

    @Test void aluguelRejeitaKmMenorNoModelo() {
        Aluguel a = aluguel();
        assertThrows(IllegalArgumentException.class, () -> a.finalizar(AGORA.plusHours(2), 999, null));
    }

    @Test void aluguelRejeitaDevolucaoAntesDaRetirada() {
        Aluguel a = aluguel();
        assertThrows(IllegalArgumentException.class, () -> a.finalizar(AGORA.minusHours(1), 1100, null));
    }

    // #8 (parte do model)
    @Test void veiculoNaoAceitaHodometroRetrocedendo() {
        Veiculo v = veiculo();
        assertThrows(IllegalArgumentException.class, () -> v.setQuilometragemAtual(10));
        assertEquals(1000, v.getQuilometragemAtual());
    }
}
