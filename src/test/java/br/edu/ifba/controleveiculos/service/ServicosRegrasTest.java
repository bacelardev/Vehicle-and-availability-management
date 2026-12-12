package br.edu.ifba.controleveiculos.service;

import br.edu.ifba.controleveiculos.model.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** Regras da camada service (RELATORIO_EXCECOES.md). */
class ServicosRegrasTest {

    static final String CPF_A = "52998224725";
    static final String CPF_B = "11144477735";

    /** Frota com dois veículos e todos os serviços ligados, usando o relógio do sistema. */
    static final class Frota {
        final ServicoUsuario usuarios = new ServicoUsuario(5);
        final Usuario admin = usuarios.cadastrarAdministradorInicial("Admin", "admin@example.test", "senha-segura");
        final Usuario atendente = usuarios.cadastrar(admin, "Atendente", "atendente@example.test",
                "senha-segura", PerfilUsuario.ATENDENTE);
        final Categoria categoria = new Categoria(1, "Sedan", "");
        final VeiculoService veiculos = new VeiculoService();
        final ManutencaoService manutencao = new ManutencaoService(veiculos);
        final ReservaService reservas = new ReservaService(veiculos, manutencao);
        final AluguelService alugueis = new AluguelService(new AluguelRepository(), new HistoricoAluguel(),
                veiculos, reservas, manutencao);
        final LocalDateTime agora = LocalDateTime.now();

        Frota() {
            manutencao.conectarReservas(reservas);
            veiculos.cadastrar(admin, "ABC1234", "Marca", "Modelo", 2024, 100, categoria, 5, 1000);
            veiculos.cadastrar(admin, "XYZ9999", "Marca", "Outro", 2024, 100, categoria, 5, 1000);
        }
    }

    // #1
    @Test void atendenteNaoCadastraVeiculo() {
        Frota f = new Frota();
        assertThrows(SecurityException.class, () -> f.veiculos.cadastrar(f.atendente, "AAA1111", "M", "X",
                2024, 100, f.categoria, 5, 0));
        assertThrows(SecurityException.class, () -> f.veiculos.cadastrar(null, "AAA1111", "M", "X",
                2024, 100, f.categoria, 5, 0));
        assertEquals(2, f.veiculos.totalVeiculos());
    }

    @Test void atendenteNaoRemoveVeiculo() {
        Frota f = new Frota();
        assertThrows(SecurityException.class, () -> f.veiculos.removerPorPlaca(f.atendente, "ABC1234"));
        assertTrue(f.veiculos.existe("ABC1234"));
    }

    @Test void atendenteOrdenaMasAdminRemove() {
        Frota f = new Frota();
        assertDoesNotThrow(() -> f.veiculos.ordenar(f.atendente, java.util.Comparator.comparing(Veiculo::getPlaca)));
        assertDoesNotThrow(() -> f.veiculos.removerPorPlaca(f.admin, "XYZ9999"));
    }

    // #2
    @Test void alterarDadosSemSolicitanteNaoEPublico() {
        assertThrows(NoSuchMethodException.class, () -> ServicoUsuario.class.getMethod("alterarDados",
                int.class, String.class, String.class, String.class, PerfilUsuario.class));
        assertThrows(NoSuchMethodException.class, () -> ServicoUsuario.class.getMethod("cadastrar",
                String.class, String.class, String.class, PerfilUsuario.class));
        assertThrows(NoSuchMethodException.class, () -> ServicoUsuario.class.getMethod("buscarPorId", int.class));
        assertThrows(NoSuchMethodException.class, () -> ServicoUsuario.class.getMethod("listarTodos"));
    }

    @Test void adminInicialSoUmaVez() {
        ServicoUsuario s = new ServicoUsuario(5);
        s.cadastrarAdministradorInicial("Admin", "admin@example.test", "senha-segura");
        assertThrows(IllegalStateException.class,
                () -> s.cadastrarAdministradorInicial("Outro", "outro@example.test", "senha-segura"));
    }

    // #3
    @Test void naoBloqueiaManutencaoDeVeiculoAlugado() {
        Frota f = new Frota();
        f.alugueis.registrarRetirada("ABC1234", CPF_A, f.agora.plusDays(1));
        assertThrows(VeiculoIndisponivelException.class, () -> f.manutencao.registrarManutencao("ABC1234",
                "Freio", TipoManutencao.CORRETIVA, PrioridadeManutencao.ALTA, 1000, null, null));
        assertEquals(StatusVeiculo.ALUGADO, f.veiculos.getStatus("ABC1234"));
    }

    // #4
    @Test void cancelarReservaNaoLiberaVeiculoAlugado() {
        Frota f = new Frota();
        f.reservas.reservar("ABC1234", CPF_A, f.agora.plusHours(1), f.agora.plusDays(1));
        Reserva segunda = f.reservas.reservar("ABC1234", CPF_B, f.agora.plusDays(5), f.agora.plusDays(6));
        f.alugueis.registrarRetirada("ABC1234", CPF_A, null);
        f.reservas.cancelar(segunda.getId());
        assertEquals(StatusVeiculo.ALUGADO, f.veiculos.getStatus("ABC1234"));
    }

    // #5
    @Test void cancelarManutencaoIgnoraOutrosVeiculos() {
        Frota f = new Frota();
        Manutencao a = f.manutencao.registrarManutencao("ABC1234", "x", TipoManutencao.PREVENTIVA,
                PrioridadeManutencao.BAIXA, 1000, null, null);
        f.manutencao.registrarManutencao("XYZ9999", "y", TipoManutencao.PREVENTIVA,
                PrioridadeManutencao.BAIXA, 1000, null, null);
        f.manutencao.cancelar(a.getId());
        assertEquals(StatusVeiculo.DISPONIVEL, f.veiculos.getStatus("ABC1234"));
        assertEquals(StatusVeiculo.MANUTENCAO, f.veiculos.getStatus("XYZ9999"));
    }

    // #6
    @Test void atenderProximoNaoAfetaVeiculoAlugado() {
        Frota f = new Frota();
        f.veiculos.atualizarQuilometragem("ABC1234", 20000);
        f.manutencao.identificarNecessidades(f.veiculos, 10000);
        f.alugueis.registrarRetirada("ABC1234", CPF_A, f.agora.plusDays(1));
        assertThrows(VeiculoIndisponivelException.class, f.manutencao::atenderProximo);
        assertEquals(StatusVeiculo.ALUGADO, f.veiculos.getStatus("ABC1234"));
    }

    @Test void identificarNecessidadesNaoDuplica() {
        Frota f = new Frota();
        f.veiculos.atualizarQuilometragem("ABC1234", 20000);
        f.manutencao.identificarNecessidades(f.veiculos, 10000);
        f.manutencao.identificarNecessidades(f.veiculos, 10000);
        assertEquals(1, f.manutencao.listarAtivas().tamanho());
    }

    @Test void identificarNecessidadesIgnoraVeiculoAlugado() {
        Frota f = new Frota();
        f.veiculos.atualizarQuilometragem("ABC1234", 20000);
        f.alugueis.registrarRetirada("ABC1234", CPF_A, f.agora.plusDays(1));
        assertTrue(f.manutencao.identificarNecessidades(f.veiculos, 10000).vazia());
    }

    // #8 (serviço)
    @Test void hodometroNaoRetrocede() {
        Frota f = new Frota();
        assertThrows(RegraNegocioException.class, () -> f.veiculos.atualizarQuilometragem("ABC1234", 10));
    }

    // #9
    @Test void retiradaAntecipadaNaoSobrepoeReservaDeOutro() {
        Frota f = new Frota();
        f.reservas.reservar("ABC1234", CPF_A, f.agora.plusDays(9), f.agora.plusDays(10));
        f.reservas.reservar("ABC1234", CPF_B, f.agora.plusDays(4), f.agora.plusDays(5));
        assertThrows(VeiculoIndisponivelException.class, () -> f.alugueis.registrarRetirada("ABC1234", CPF_A, null));
        assertEquals(StatusVeiculo.RESERVADO, f.veiculos.getStatus("ABC1234"));
    }

    // #10 / C4
    @Test void retiradaExigeCpfValido() {
        Frota f = new Frota();
        assertThrows(RegraNegocioException.class, () -> f.alugueis.registrarRetirada("ABC1234", "  ", f.agora.plusDays(1)));
        assertThrows(RegraNegocioException.class, () -> f.alugueis.registrarRetirada("ABC1234", "123", f.agora.plusDays(1)));
        assertThrows(RegraNegocioException.class, () -> f.alugueis.registrarRetirada("ABC1234", null, f.agora.plusDays(1)));
        assertEquals(StatusVeiculo.DISPONIVEL, f.veiculos.getStatus("ABC1234"));
    }

    @Test void reservaExigeCpfValido() {
        Frota f = new Frota();
        assertThrows(RegraNegocioException.class,
                () -> f.reservas.reservar("ABC1234", "", f.agora.plusDays(1), f.agora.plusDays(2)));
    }

    @Test void cpfFormatadoEncontraAReserva() {
        Frota f = new Frota();
        f.reservas.reservar("ABC1234", "529.982.247-25", f.agora.plusHours(1), f.agora.plusDays(1));
        assertNotNull(f.alugueis.registrarRetirada("ABC1234", CPF_A, null).getReservaId());
    }

    // #11
    @Test void reservaNaoPodeSerNoPassado() {
        Frota f = new Frota();
        assertThrows(RegraNegocioException.class,
                () -> f.reservas.reservar("ABC1234", CPF_A, f.agora.minusDays(1), f.agora.plusDays(1)));
    }

    // #12
    @Test void disponibilidadeRejeitaPeriodoInvertido() {
        Frota f = new Frota();
        DisponibilidadeService d = new DisponibilidadeService(f.veiculos, f.reservas, f.manutencao);
        assertThrows(IllegalArgumentException.class, () -> d.estaDisponivel("ABC1234", f.agora.plusDays(2), f.agora));
        assertThrows(IllegalArgumentException.class, () -> d.estaDisponivel("ABC1234", null, null));
        assertThrows(IllegalArgumentException.class, () -> d.listarDisponiveis(f.agora, f.agora));
    }

    // #13
    @Test void naoConcluiManutencaoNaoIniciada() {
        Frota f = new Frota();
        Manutencao m = f.manutencao.registrarManutencao("ABC1234", "Revisão", TipoManutencao.PREVENTIVA,
                PrioridadeManutencao.BAIXA, 1000, null, null);
        assertThrows(RegraNegocioException.class, () -> f.manutencao.concluir(m.getId()));
        f.manutencao.iniciar(m.getId());
        assertEquals(StatusManutencao.CONCLUIDA, f.manutencao.concluir(m.getId()).getStatus());
        assertThrows(RegraNegocioException.class, () -> f.manutencao.concluir(m.getId()));
        assertThrows(RegraNegocioException.class, () -> f.manutencao.iniciar(m.getId()));
    }

    @Test void naoCancelaManutencaoJaCancelada() {
        Frota f = new Frota();
        Manutencao m = f.manutencao.registrarManutencao("ABC1234", "Revisão", TipoManutencao.PREVENTIVA,
                PrioridadeManutencao.BAIXA, 1000, null, null);
        f.manutencao.cancelar(m.getId());
        assertThrows(RegraNegocioException.class, () -> f.manutencao.cancelar(m.getId()));
    }

    // #15
    @Test void manutencaoExigeTipoEPrioridade() {
        Frota f = new Frota();
        assertThrows(RegraNegocioException.class, () -> f.manutencao.registrarManutencao("ABC1234", "x",
                null, PrioridadeManutencao.BAIXA, 1000, null, null));
        assertThrows(RegraNegocioException.class, () -> f.manutencao.registrarManutencao("ABC1234", "x",
                TipoManutencao.PREVENTIVA, null, 1000, null, null));
        assertThrows(RegraNegocioException.class, () -> f.manutencao.registrarManutencao("ABC1234", "x",
                TipoManutencao.PREVENTIVA, PrioridadeManutencao.BAIXA, -1, null, null));
    }

    @Test void naoDuplicaManutencaoAtiva() {
        Frota f = new Frota();
        f.manutencao.registrarManutencao("ABC1234", "x", TipoManutencao.PREVENTIVA,
                PrioridadeManutencao.BAIXA, 1000, null, null);
        assertThrows(RegraNegocioException.class, () -> f.manutencao.registrarManutencao("ABC1234", "y",
                TipoManutencao.CORRETIVA, PrioridadeManutencao.ALTA, 1000, null, null));
    }

    // #16
    @Test void cadastroRejeitaPlacaInvalida() {
        Frota f = new Frota();
        assertThrows(RegraNegocioException.class, () -> f.veiculos.cadastrar(f.admin, "12-ABC", "M", "X",
                2024, 100, f.categoria, 5, 0));
        assertDoesNotThrow(() -> f.veiculos.cadastrar(f.admin, "BRA2E19", "M", "X", 2024, 100, f.categoria, 5, 0));
    }

    @Test void cadastroRejeitaDiariaNaN() {
        Frota f = new Frota();
        assertThrows(RegraNegocioException.class, () -> f.veiculos.cadastrar(f.admin, "AAA1111", "M", "X",
                2024, Double.NaN, f.categoria, 5, 0));
        assertThrows(RegraNegocioException.class, () -> f.veiculos.cadastrar(f.admin, "AAA1111", "M", "X",
                2024, 100, f.categoria, 5, Double.POSITIVE_INFINITY));
    }

    @Test void cadastroRejeitaAnoInvalido() {
        Frota f = new Frota();
        assertThrows(RegraNegocioException.class, () -> f.veiculos.cadastrar(f.admin, "AAA1111", "M", "X",
                1800, 100, f.categoria, 5, 0));
    }

    @Test void cadastroRejeitaModeloEmBranco() {
        Frota f = new Frota();
        assertThrows(RegraNegocioException.class, () -> f.veiculos.cadastrar(f.admin, "AAA1111", "M", " ",
                2024, 100, f.categoria, 5, 0));
        assertThrows(RegraNegocioException.class, () -> f.veiculos.cadastrar(f.admin, "AAA1111", null, "X",
                2024, 100, f.categoria, 5, 0));
    }

    // #18
    @Test void listarRetornaCopia() {
        Frota f = new Frota();
        f.veiculos.listar().adicionar(new Veiculo(9, "ABC1234", "M", "X", 2024, 1, f.categoria, 1, 0));
        assertEquals(2, f.veiculos.totalVeiculos());
        f.reservas.reservar("ABC1234", CPF_A, f.agora.plusDays(1), f.agora.plusDays(2));
        f.reservas.listar().limpar();
        assertEquals(1, f.reservas.listar().tamanho());
    }

    // #20
    @Test void emailComDuasArrobasEInvalido() {
        Frota f = new Frota();
        assertThrows(IllegalArgumentException.class, () -> f.usuarios.cadastrar(f.admin, "X", "a@@b",
                "senha-segura", PerfilUsuario.ATENDENTE));
        assertThrows(IllegalArgumentException.class, () -> f.usuarios.cadastrar(f.admin, "X", "a b@c.com",
                "senha-segura", PerfilUsuario.ATENDENTE));
    }

    // #21
    @Test void categoriaDuplicadaIgnoraCaixa() {
        CategoriaService c = new CategoriaService();
        c.cadastrar("SUV", "");
        assertThrows(RegraNegocioException.class, () -> c.cadastrar("suv", ""));
    }

    // #33
    @Test void buscarCategoriaInexistenteLanca() {
        assertThrows(RegraNegocioException.class, () -> new CategoriaService().buscarPorId(999));
    }

    @Test void buscarVeiculoObrigatorioLanca() {
        Frota f = new Frota();
        assertThrows(RegraNegocioException.class, () -> f.veiculos.buscarObrigatorio("ZZZ9999"));
    }

    @Test void filaDeManutencaoVaziaLanca() {
        Frota f = new Frota();
        assertThrows(RegraNegocioException.class, f.manutencao::atenderProximo);
        assertThrows(RegraNegocioException.class, f.manutencao::proximoDaFila);
    }

    // #34
    @Test void consultaPeriodoNullLanca() {
        Frota f = new Frota();
        assertThrows(IllegalArgumentException.class,
                () -> f.reservas.existeReservaAtivaNoPeriodo(null, f.agora, f.agora.plusDays(1)));
        assertThrows(IllegalArgumentException.class,
                () -> f.manutencao.temManutencaoAtivaNoPeriodo("ABC1234", null, f.agora));
        assertThrows(IllegalArgumentException.class,
                () -> new AluguelRepository().buscarEmAndamentoPorPlaca(null));
    }

    // #35
    @Test void limiteKmZeroLanca() {
        Frota f = new Frota();
        assertThrows(IllegalArgumentException.class, () -> f.manutencao.identificarNecessidades(f.veiculos, 0));
    }

    // #36
    @Test void servicoExigeDependencias() {
        Frota f = new Frota();
        assertThrows(NullPointerException.class, () -> new ReservaService(null, f.manutencao));
        assertThrows(NullPointerException.class, () -> new ManutencaoService(null));
        assertThrows(NullPointerException.class, () -> new DisponibilidadeService(null, f.reservas, f.manutencao));
        assertThrows(NullPointerException.class, () -> new AluguelService(new AluguelRepository(), null,
                f.veiculos, f.reservas, f.manutencao));
    }

    // A1: o serviço arredonda a km atual antes de comparar
    @Test void hodometroComparaComKmArredondada() {
        Frota f = new Frota();
        f.veiculos.cadastrar(f.admin, "DEF5678", "M", "X", 2024, 100, f.categoria, 5, 1000.7);
        assertThrows(RegraNegocioException.class, () -> f.veiculos.atualizarQuilometragem("DEF5678", 1000));
        assertEquals(1000.7, f.veiculos.buscarObrigatorio("DEF5678").getQuilometragemAtual());
    }

    @Test void hodometroAceitaKmIgualAoArredondamento() {
        Frota f = new Frota();
        f.veiculos.cadastrar(f.admin, "DEF5678", "M", "X", 2024, 100, f.categoria, 5, 1000.4);
        assertDoesNotThrow(() -> f.veiculos.atualizarQuilometragem("DEF5678", 1000));
        assertEquals(1000.4, f.veiculos.buscarObrigatorio("DEF5678").getQuilometragemAtual());
        f.veiculos.atualizarQuilometragem("DEF5678", 1050);
        assertEquals(1050, f.veiculos.buscarObrigatorio("DEF5678").getQuilometragemAtual());
    }

    // A3a: devolução respeita reservas futuras
    @Test void devolucaoComReservaFuturaDeixaReservado() {
        Frota f = new Frota();
        f.reservas.reservar("ABC1234", CPF_A, f.agora.plusHours(1), f.agora.plusDays(1));
        f.reservas.reservar("ABC1234", CPF_B, f.agora.plusDays(5), f.agora.plusDays(6));
        f.alugueis.registrarRetirada("ABC1234", CPF_A, null);
        f.alugueis.registrarDevolucao("ABC1234", 1100);
        assertEquals(StatusVeiculo.RESERVADO, f.veiculos.getStatus("ABC1234"));
    }

    @Test void devolucaoSemReservaDeixaDisponivel() {
        Frota f = new Frota();
        f.alugueis.registrarRetirada("ABC1234", CPF_A, f.agora.plusDays(1));
        f.alugueis.registrarDevolucao("ABC1234", 1100);
        assertEquals(StatusVeiculo.DISPONIVEL, f.veiculos.getStatus("ABC1234"));
    }

    // A3b: fim da manutenção restaura RESERVADO se houver reserva ativa
    @Test void concluirManutencaoRestauraReservado() {
        Frota f = new Frota();
        f.reservas.reservar("ABC1234", CPF_A, f.agora.plusDays(3), f.agora.plusDays(4));
        Manutencao m = f.manutencao.registrarManutencao("ABC1234", "Revisão", TipoManutencao.PREVENTIVA,
                PrioridadeManutencao.BAIXA, 1000, null, null);
        f.manutencao.iniciar(m.getId());
        f.manutencao.concluir(m.getId());
        assertEquals(StatusVeiculo.RESERVADO, f.veiculos.getStatus("ABC1234"));
    }

    @Test void cancelarManutencaoRestauraReservado() {
        Frota f = new Frota();
        f.reservas.reservar("ABC1234", CPF_A, f.agora.plusDays(3), f.agora.plusDays(4));
        Manutencao m = f.manutencao.registrarManutencao("ABC1234", "Revisão", TipoManutencao.PREVENTIVA,
                PrioridadeManutencao.BAIXA, 1000, null, null);
        f.manutencao.cancelar(m.getId());
        assertEquals(StatusVeiculo.RESERVADO, f.veiculos.getStatus("ABC1234"));
    }

    @Test void concluirManutencaoSemReservaRestauraDisponivel() {
        Frota f = new Frota();
        Manutencao m = f.manutencao.registrarManutencao("ABC1234", "Revisão", TipoManutencao.PREVENTIVA,
                PrioridadeManutencao.BAIXA, 1000, null, null);
        f.manutencao.iniciar(m.getId());
        f.manutencao.concluir(m.getId());
        assertEquals(StatusVeiculo.DISPONIVEL, f.veiculos.getStatus("ABC1234"));
    }
}
