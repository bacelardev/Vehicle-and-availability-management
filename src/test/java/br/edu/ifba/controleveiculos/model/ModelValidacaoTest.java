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

    // #14
    @Test void reservaCanceladaNaoVoltaAtiva() {
        Reserva r = new Reserva(1, "ABC1234", CPF, AGORA, AGORA.plusDays(1));
        r.setStatus(StatusReserva.CANCELADA);
        assertThrows(IllegalStateException.class, () -> r.setStatus(StatusReserva.ATIVA));
        assertThrows(IllegalStateException.class, () -> r.setStatus(StatusReserva.UTILIZADA));
    }

    @Test void manutencaoFinalizadaNaoMudaDeStatus() {
        Manutencao m = new Manutencao(1, "ABC1234", "Revisão", TipoManutencao.PREVENTIVA,
                PrioridadeManutencao.BAIXA, 1000, null, null);
        assertThrows(IllegalStateException.class, () -> m.setStatus(StatusManutencao.CONCLUIDA));
        m.setStatus(StatusManutencao.CANCELADA);
        assertThrows(IllegalStateException.class, () -> m.setStatus(StatusManutencao.AGENDADA));
    }

    @Test void veiculoEmManutencaoNaoPodeSerAlugado() {
        Veiculo v = veiculo();
        v.setStatus(StatusVeiculo.MANUTENCAO);
        assertThrows(IllegalStateException.class, () -> v.setStatus(StatusVeiculo.ALUGADO));
    }

    // #17
    @Test void veiculoExigeCategoria() {
        assertThrows(NullPointerException.class, () -> new Veiculo(1, "ABC1234", "Marca", "Modelo",
                2024, 100, null, 5, 0));
    }

    @Test void setterRejeitaDiariaNegativa() {
        Veiculo v = veiculo();
        assertThrows(IllegalArgumentException.class, () -> v.setValorDiaria(-1));
        assertThrows(IllegalArgumentException.class, () -> v.setValorDiaria(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> v.setCapacidadePassageiros(0));
        assertThrows(IllegalArgumentException.class, () -> v.setModelo(" "));
    }

    // #19
    @Test void usuarioExigePerfil() {
        assertThrows(NullPointerException.class, () -> new Usuario(1, "a", "a@x.com", "123456", null));
        assertThrows(IllegalArgumentException.class,
                () -> new Usuario(1, " ", "a@x.com", "123456", PerfilUsuario.ATENDENTE));
    }

    // #22
    @Test void categoriaExigeNome() {
        assertThrows(IllegalArgumentException.class, () -> new Categoria(1, " ", ""));
        Categoria c = new Categoria(1, "Sedan", "");
        assertThrows(IllegalArgumentException.class, () -> c.setNome(null));
        assertEquals("Sedan", c.getNome());
    }

    // #23
    @Test void clienteRejeitaCpfInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> new Cliente(1, "Ana", "111.111.111-11", "71999998888", "ana@x.com", "12345678901"));
        assertDoesNotThrow(() -> new Cliente(1, "Ana", "529.982.247-25", "(71) 99999-8888", "ana@x.com", "12345678901"));
    }

    @Test void clienteRejeitaCnhInvalida() {
        assertThrows(IllegalArgumentException.class,
                () -> new Cliente(1, "Ana", CPF, "71999998888", "ana@x.com", "12"));
    }

    @Test void clienteRejeitaEmailInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> new Cliente(1, "Ana", CPF, "71999998888", "x", "12345678901"));
    }

    @Test void clienteRejeitaTelefoneInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> new Cliente(1, "Ana", CPF, "123", "ana@x.com", "12345678901"));
    }

    // #24
    @Test void aluguelRejeitaPrevistaAntesDaRetirada() {
        assertThrows(IllegalArgumentException.class,
                () -> new Aluguel(1, "ABC1234", CPF, null, AGORA, 1000, AGORA.minusHours(1)));
        assertThrows(IllegalArgumentException.class,
                () -> new Aluguel(1, "ABC1234", CPF, null, AGORA, -1, AGORA.plusDays(1)));
        assertThrows(IllegalArgumentException.class,
                () -> new Aluguel(1, "ABC1234", " ", null, AGORA, 1000, AGORA.plusDays(1)));
    }

    // #25
    @Test void reservaModeloRejeitaFimAntesInicio() {
        assertThrows(IllegalArgumentException.class,
                () -> new Reserva(1, "ABC1234", CPF, AGORA, AGORA.minusHours(1)));
    }

    @Test void manutencaoModeloRejeitaFimAntesInicio() {
        assertThrows(IllegalArgumentException.class, () -> new Manutencao(1, "ABC1234", "Revisão",
                TipoManutencao.PREVENTIVA, PrioridadeManutencao.BAIXA, 1000, AGORA, AGORA.minusHours(1)));
        assertThrows(IllegalArgumentException.class, () -> new Manutencao(1, "ABC1234", " ",
                TipoManutencao.PREVENTIVA, PrioridadeManutencao.BAIXA, 1000, null, null));
        assertThrows(IllegalArgumentException.class, () -> new Manutencao(1, "ABC1234", "Revisão",
                TipoManutencao.PREVENTIVA, PrioridadeManutencao.BAIXA, -5, null, null));
    }

    // #26
    @Test void historicoRejeitaAluguelEmAndamento() {
        HistoricoAluguel h = new HistoricoAluguel();
        assertThrows(IllegalStateException.class, () -> h.registrar(aluguel()));
        assertThrows(NullPointerException.class, () -> h.registrar(null));
        assertTrue(h.estaVazio());
    }

    // #35 (parte do model)
    @Test void limiteKmZeroLancaNaPrioridade() {
        assertThrows(IllegalArgumentException.class, () -> PrioridadeManutencao.aPartirDeKm(5, 0));
    }

    // A1: sem tolerância de 1 km no model
    @Test void hodometroNaoAceitaFracaoMenor() {
        Veiculo v = new Veiculo(1, "ABC1234", "Marca", "Modelo", 2024, 100,
                new Categoria(1, "Sedan", ""), 5, 1000.7);
        assertThrows(IllegalArgumentException.class, () -> v.setQuilometragemAtual(1000.2));
        assertEquals(1000.7, v.getQuilometragemAtual());
    }
}
