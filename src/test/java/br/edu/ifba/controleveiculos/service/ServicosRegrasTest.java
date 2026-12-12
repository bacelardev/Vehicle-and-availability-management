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
}
