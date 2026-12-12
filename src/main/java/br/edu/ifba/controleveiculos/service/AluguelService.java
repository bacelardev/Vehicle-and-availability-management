package br.edu.ifba.controleveiculos.service;

import br.edu.ifba.controleveiculos.model.Aluguel;
import br.edu.ifba.controleveiculos.model.Cpf;
import br.edu.ifba.controleveiculos.model.DevolucaoResultado;
import br.edu.ifba.controleveiculos.model.HistoricoAluguel;
import br.edu.ifba.controleveiculos.model.ReservaInfo;
import br.edu.ifba.controleveiculos.model.StatusVeiculo;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Regras de US05 (Retirada) e US06 (Devolução) — aluguéis e quilometragem.
 * <p>
 * (contribuição de Mateus Almeida). Preserva a lógica original:
 * RN04 (km devolução ≥ km retirada), cálculo de atraso e encaminhamento para
 * manutenção quando o veículo atingir o limite de quilometragem.
 */
public class AluguelService {

    private final AluguelRepository repositorio;
    private final HistoricoAluguel historico;
    private final VeiculoPort veiculos;
    private final ReservaPort reservas;
    private final ManutencaoPort manutencao;
    private final Clock relogio;

    public AluguelService(AluguelRepository repositorio, HistoricoAluguel historico,
                          VeiculoPort veiculos, ReservaPort reservas, ManutencaoPort manutencao) {
        this(repositorio, historico, veiculos, reservas, manutencao, Clock.systemDefaultZone());
    }

    /** Construtor com relógio injetável (usado nos testes de atraso). */
    public AluguelService(AluguelRepository repositorio, HistoricoAluguel historico,
                          VeiculoPort veiculos, ReservaPort reservas, ManutencaoPort manutencao,
                          Clock relogio) {
        this.repositorio = Objects.requireNonNull(repositorio, "Repositório é obrigatório.");
        this.historico = Objects.requireNonNull(historico, "Histórico é obrigatório.");
        this.veiculos = Objects.requireNonNull(veiculos, "VeiculoPort é obrigatório.");
        this.reservas = Objects.requireNonNull(reservas, "ReservaPort é obrigatório.");
        this.manutencao = Objects.requireNonNull(manutencao, "ManutencaoPort é obrigatório.");
        this.relogio = Objects.requireNonNull(relogio, "Relógio é obrigatório.");
    }

    /**
     * US05 — registra a retirada.
     *
     * @param dataPrevistaDevolucao obrigatória quando não há reserva; quando há
     *                              reserva, pode ser null e usa-se o fim da reserva.
     */
    public Aluguel registrarRetirada(String placa, String clienteId, LocalDateTime dataPrevistaDevolucao) {
        // #10 / C4: cliente identificado por CPF válido (guardado só com dígitos)
        if (!Cpf.valido(clienteId)) {
            throw new RegraNegocioException("CPF do cliente inválido: " + clienteId);
        }
        String cpf = Cpf.normalizar(clienteId);

        // GDV-60: identificar o veículo
        if (!veiculos.existe(placa)) {
            throw new RegraNegocioException("Veículo não encontrado: " + placa);
        }
        if (repositorio.buscarEmAndamentoPorPlaca(placa).isPresent()) {
            throw new VeiculoIndisponivelException("O veículo " + placa + " já está em um aluguel em andamento.");
        }

        // GDV-61: reserva relacionada, quando existir
        Optional<ReservaInfo> reserva = reservas.buscarReservaAtiva(placa, cpf);

        // GDV-64 / GDV-65: validar disponibilidade e impedir retirada indisponível
        StatusVeiculo status = veiculos.getStatus(placa);
        boolean liberado = status == StatusVeiculo.DISPONIVEL
                || (status == StatusVeiculo.RESERVADO && reserva.isPresent());
        if (!liberado) {
            String motivo = (status == StatusVeiculo.RESERVADO)
                    ? "está reservado para outro cliente"
                    : "está com status " + status;
            throw new VeiculoIndisponivelException("Retirada negada: o veículo " + placa + " " + motivo + ".");
        }

        LocalDateTime agora = LocalDateTime.now(relogio);
        LocalDateTime prevista = reserva.map(ReservaInfo::getFim).orElse(dataPrevistaDevolucao);
        if (prevista == null) {
            throw new RegraNegocioException("Informe a data prevista de devolução (não há reserva para este veículo).");
        }
        if (!prevista.isAfter(agora)) {
            throw new RegraNegocioException("A data prevista de devolução deve ser posterior à retirada.");
        }
        // #9: o período de uso não pode invadir manutenção agendada (RN03) nem reserva de outro cliente (RN02)
        if (manutencao.temManutencaoAtivaNoPeriodo(placa, agora, prevista)) {
            throw new VeiculoIndisponivelException("Retirada negada: o veículo " + placa
                    + " tem manutenção agendada antes da devolução prevista.");
        }
        long reservaPropria = reserva.map(ReservaInfo::getId).orElse(-1L);
        if (reservas.existeOutraReservaAtivaNoPeriodo(placa, agora, prevista, reservaPropria)) {
            throw new VeiculoIndisponivelException("Retirada negada: o período até " + prevista
                    + " invade a reserva de outro cliente para o veículo " + placa + ".");
        }

        // GDV-59 / 62 / 67: registrar retirada, data/hora e início do período de utilização
        int kmInicial = veiculos.getQuilometragem(placa);
        Long reservaId = reserva.map(ReservaInfo::getId).orElse(null);
        Aluguel aluguel = new Aluguel(repositorio.gerarId(), placa.toUpperCase(), cpf, reservaId,
                agora, kmInicial, prevista);
        repositorio.salvar(aluguel);

        // GDV-63: atualizar o status do veículo
        veiculos.atualizarStatus(placa, StatusVeiculo.ALUGADO);
        reserva.ifPresent(r -> reservas.marcarComoUtilizada(r.getId()));
        return aluguel;
    }

    /** US06 — devolução sem observações. */
    public DevolucaoResultado registrarDevolucao(String placa, int kmDevolucao) {
        return registrarDevolucao(placa, kmDevolucao, null);
    }

    /**
     * US06 — registra a devolução.
     * Calcula km percorridos (RN04) e atraso, grava no histórico e, conforme a
     * necessidade de manutenção, encaminha o veículo para manutenção ou o libera
     * para novas reservas.
     */
    public DevolucaoResultado registrarDevolucao(String placa, int kmDevolucao, String observacoes) {
        if (placa == null || placa.isBlank()) {
            throw new RegraNegocioException("A placa é obrigatória.");
        }
        // GDV-70: identificar o veículo em utilização
        Aluguel aluguel = repositorio.buscarEmAndamentoPorPlaca(placa)
                .orElseThrow(() -> new RegraNegocioException(
                        "Não há aluguel em andamento para o veículo " + placa));

        // RN04: km de devolução não pode ser menor que a de retirada
        if (kmDevolucao < aluguel.getKmRetirada()) {
            throw new RegraNegocioException("A quilometragem de devolução (" + kmDevolucao
                    + ") não pode ser menor que a de retirada (" + aluguel.getKmRetirada() + ").");
        }

        // GDV-71 / 73: data/hora e informações da devolução
        aluguel.finalizar(LocalDateTime.now(relogio), kmDevolucao, observacoes);
        historico.registrar(aluguel);
        veiculos.atualizarQuilometragem(placa, kmDevolucao);

        // GDV-74: atraso
        Duration atraso = aluguel.calcularAtraso();

        // GDV-72 / 75 / 76: status do veículo + encaminhamento para manutenção
        boolean manutencaoNecessaria = manutencao.necessitaManutencao(placa, kmDevolucao);
        if (manutencaoNecessaria) {
            manutencao.encaminharParaManutencao(placa,
                    "Necessidade identificada na devolução (" + kmDevolucao + " km).");
            veiculos.atualizarStatus(placa, StatusVeiculo.MANUTENCAO);
        } else if (manutencao.temManutencaoAtiva(placa)) {
            // #3: manutenção ativa continua bloqueando o veículo (RN03)
            veiculos.atualizarStatus(placa, StatusVeiculo.MANUTENCAO);
        } else if (reservas.existeReservaAtiva(placa)) {
            // A3a: reserva futura de outro cliente mantém o veículo reservado
            veiculos.atualizarStatus(placa, StatusVeiculo.RESERVADO);
        } else {
            veiculos.atualizarStatus(placa, StatusVeiculo.DISPONIVEL);
        }

        return new DevolucaoResultado(aluguel, aluguel.calcularKmPercorridos(), atraso, manutencaoNecessaria);
    }

    /** Aluguéis ainda não devolvidos, na ordem de retirada. */
    public List<Aluguel> listarEmAndamento() {
        return repositorio.listarTodos().stream().filter(Aluguel::estaEmAndamento).toList();
    }

    /** Soma dos km percorridos em todos os aluguéis finalizados do histórico. */
    public int totalKmPercorridos() {
        int total = 0;
        for (Aluguel a : historico.listarTodos()) total += a.calcularKmPercorridos();
        return total;
    }

    public List<Aluguel> consultarHistorico() {
        return historico.listarMaisRecentesPrimeiro();
    }

    public List<Aluguel> consultarHistoricoPorPlaca(String placa) {
        return historico.consultarPorPlaca(placa);
    }

    public List<Aluguel> consultarHistoricoPorCliente(String clienteId) {
        return historico.consultarPorCliente(Cpf.normalizar(clienteId));
    }
}
