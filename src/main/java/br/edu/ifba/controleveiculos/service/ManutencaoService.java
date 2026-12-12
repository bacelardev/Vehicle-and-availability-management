package br.edu.ifba.controleveiculos.service;

import br.edu.ifba.controleveiculos.model.Manutencao;
import br.edu.ifba.controleveiculos.model.PrioridadeManutencao;
import br.edu.ifba.controleveiculos.model.StatusManutencao;
import br.edu.ifba.controleveiculos.model.StatusVeiculo;
import br.edu.ifba.controleveiculos.model.TipoManutencao;
import br.edu.ifba.controleveiculos.model.Veiculo;
import br.edu.ifba.controleveiculos.structures.Fila;
import br.edu.ifba.controleveiculos.structures.FilaPrioridade;
import br.edu.ifba.controleveiculos.structures.Lista;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Gestão de manutenção de veículos (Rodolfo — US07/US08).
 * <p>
 * Regras aplicadas:
 * <ul>
 *   <li>RN03: ao bloquear para manutenção, o veículo recebe status MANUTENCAO e
 *       não pode ser reservado ou alugado;</li>
 *   <li>RN03: manutenção ativa em período bloqueado impede disponibilidade;</li>
 *   <li>US08: identifica veículos que atingiram o limite de quilometragem.</li>
 * </ul>
 * Ciclo de vida: AGENDADA → {@link #iniciar} → EM_ANDAMENTO → {@link #concluir};
 * {@link #cancelar} vale para as duas primeiras.
 * <p>
 * Consome as estruturas acadêmicas {@link Fila} (FIFO) e
 * {@link FilaPrioridade} (atendimento prioritário), conforme documentação.
 */
public class ManutencaoService implements ManutencaoPort {

    private final VeiculoPort veiculos;
    private final Lista<Manutencao> todos = new Lista<>();
    private final Fila<Manutencao> filaEspera = new Fila<>();
    private final FilaPrioridade<Manutencao> filaPrioridade = new FilaPrioridade<>();
    private final long[] proximoId = {1};
    private int limiteKmManutencao = 10000;
    private ReservaPort reservas;

    public ManutencaoService(VeiculoPort veiculos) {
        this.veiculos = Objects.requireNonNull(veiculos, "VeiculoPort é obrigatório.");
    }

    /**
     * Liga o módulo de reservas (injeção por setter, pois o ReservaService já
     * depende deste serviço). Sem ele, o fim da manutenção sempre libera como DISPONIVEL.
     */
    public void conectarReservas(ReservaPort reservas) {
        this.reservas = Objects.requireNonNull(reservas, "ReservaPort é obrigatório.");
    }

    public int getLimiteKmManutencao() {
        return limiteKmManutencao;
    }

    public void setLimiteKmManutencao(int limiteKmManutencao) {
        if (limiteKmManutencao <= 0) {
            throw new IllegalArgumentException("Limite de km para manutenção deve ser positivo.");
        }
        this.limiteKmManutencao = limiteKmManutencao;
    }

    // ---- ManutencaoPort ----

    @Override
    public boolean necessitaManutencao(String placa, int kmAtual) {
        return kmAtual >= limiteKmManutencao;
    }

    /**
     * Encaminha o veículo para manutenção (usado na devolução). Se já houver
     * manutenção ativa para a placa, apenas bloqueia o veículo, sem duplicar.
     */
    @Override
    public void encaminharParaManutencao(String placa, String motivo) {
        if (!veiculos.existe(placa)) {
            throw new RegraNegocioException("Veículo não encontrado: " + placa);
        }
        if (!temManutencaoAtiva(placa)) {
            int km = veiculos.getQuilometragem(placa);
            PrioridadeManutencao prioridade = PrioridadeManutencao.aPartirDeKm(km, limiteKmManutencao);
            Manutencao m = new Manutencao(proximoId(), placa.toUpperCase(), motivo,
                    TipoManutencao.CORRETIVA, prioridade, km, LocalDateTime.now(), null);
            registrar(m);
        }
        veiculos.atualizarStatus(placa, StatusVeiculo.MANUTENCAO);
    }

    @Override
    public boolean temManutencaoAtivaNoPeriodo(String placa, LocalDateTime inicio, LocalDateTime fim) {
        Validacao.exigirArgumento(placa, "A placa");
        Validacao.exigirArgumento(inicio, "O início do período");
        Validacao.exigirArgumento(fim, "O fim do período");
        for (Manutencao m : todos) {
            if (m.estaAtiva() && m.getPlaca().equalsIgnoreCase(placa.trim()) && m.sobreponAoIntervalo(inicio, fim)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean temManutencaoAtiva(String placa) {
        Validacao.exigirArgumento(placa, "A placa");
        for (Manutencao m : todos) {
            if (m.estaAtiva() && m.getPlaca().equalsIgnoreCase(placa.trim())) return true;
        }
        return false;
    }

    // ---- US07: bloqueio / agendamento de manutenção ----

    /** Agenda uma manutenção e bloqueia o veículo para o período (RN03). */
    public Manutencao registrarManutencao(String placa, String motivo, TipoManutencao tipo,
                                          PrioridadeManutencao prioridade, int kmReferencia,
                                          LocalDateTime dataInicio, LocalDateTime dataFim) {
        if (!veiculos.existe(placa)) {
            throw new RegraNegocioException("Veículo não encontrado: " + placa);
        }
        if (motivo == null || motivo.isBlank()) {
            throw new RegraNegocioException("O motivo da manutenção é obrigatório.");
        }
        if (tipo == null || prioridade == null) {
            throw new RegraNegocioException("O tipo e a prioridade da manutenção são obrigatórios.");
        }
        if (kmReferencia < 0) {
            throw new RegraNegocioException("A quilometragem de referência não pode ser negativa.");
        }
        if (dataInicio != null && dataFim != null && !dataFim.isAfter(dataInicio)) {
            throw new RegraNegocioException("A data de fim deve ser posterior ao início.");
        }
        // #3: veículo alugado só entra em manutenção na devolução
        if (veiculos.getStatus(placa) == StatusVeiculo.ALUGADO) {
            throw new VeiculoIndisponivelException("O veículo " + placa
                    + " está alugado; registre a manutenção após a devolução.");
        }
        // #15: uma manutenção ativa por veículo
        if (temManutencaoAtiva(placa)) {
            throw new RegraNegocioException("O veículo " + placa + " já possui manutenção ativa.");
        }
        Manutencao m = new Manutencao(proximoId(), placa.toUpperCase(), motivo, tipo,
                prioridade, kmReferencia, dataInicio, dataFim);
        registrar(m);
        veiculos.atualizarStatus(placa, StatusVeiculo.MANUTENCAO);
        return m;
    }

    public Manutencao agendarBloqueio(String placa, String motivo, LocalDateTime dataInicio, LocalDateTime dataFim) {
        return registrarManutencao(placa, motivo, TipoManutencao.PREVENTIVA,
                PrioridadeManutencao.BAIXA, veiculos.getQuilometragem(placa), dataInicio, dataFim);
    }

    /** Inicia uma manutenção AGENDADA (#13); o veículo fica em MANUTENCAO. */
    public Manutencao iniciar(long id) {
        Manutencao m = buscarPorId(id);
        if (m.getStatus() != StatusManutencao.AGENDADA) {
            throw new RegraNegocioException("A manutenção " + id + " não está agendada (status "
                    + m.getStatus() + ").");
        }
        // #6: não tira um veículo alugado das mãos do cliente
        if (veiculos.getStatus(m.getPlaca()) == StatusVeiculo.ALUGADO) {
            throw new VeiculoIndisponivelException("O veículo " + m.getPlaca()
                    + " está alugado; a manutenção só pode começar após a devolução.");
        }
        filaEspera.remover(m);
        filaPrioridade.remover(m);
        m.setStatus(StatusManutencao.EM_ANDAMENTO);
        veiculos.atualizarStatus(m.getPlaca(), StatusVeiculo.MANUTENCAO);
        return m;
    }

    /** Conclui uma manutenção EM_ANDAMENTO (#13) e libera o veículo se não houver outra ativa (#5). */
    public Manutencao concluir(long id) {
        Manutencao m = buscarPorId(id);
        if (m.getStatus() == StatusManutencao.CONCLUIDA || m.getStatus() == StatusManutencao.CANCELADA) {
            throw new RegraNegocioException("A manutenção " + id + " já está finalizada.");
        }
        if (m.getStatus() != StatusManutencao.EM_ANDAMENTO) {
            throw new RegraNegocioException("A manutenção " + id + " ainda não foi iniciada.");
        }
        m.setStatus(StatusManutencao.CONCLUIDA);
        filaEspera.remover(m);
        filaPrioridade.remover(m);
        liberarSeNaoHouverOutraAtiva(m);
        return m;
    }

    public Manutencao cancelar(long id) {
        Manutencao m = buscarPorId(id);
        if (m.getStatus() == StatusManutencao.CONCLUIDA) {
            throw new RegraNegocioException("Manutenção concluída não pode ser cancelada.");
        }
        if (m.getStatus() == StatusManutencao.CANCELADA) {
            throw new RegraNegocioException("A manutenção " + id + " já está cancelada.");
        }
        m.setStatus(StatusManutencao.CANCELADA);
        filaEspera.remover(m);
        filaPrioridade.remover(m);
        liberarSeNaoHouverOutraAtiva(m);
        return m;
    }

    // ---- US08: identificação por quilometragem ----

    /**
     * Varre a frota e enfileira (na fila de prioridade) os veículos cujo
     * quilometragem atingiu ou ultrapassou o limite e que não estejam já em
     * manutenção, alugados ou com manutenção ativa (#6). Não altera o status
     * do veículo (identificação/passivo).
     */
    public Lista<Manutencao> identificarNecessidades(VeiculoService frota, int limiteKm) {
        Objects.requireNonNull(frota, "A frota é obrigatória.");
        if (limiteKm <= 0) {
            throw new IllegalArgumentException("O limite de km deve ser positivo.");
        }
        Lista<Manutencao> identificados = new Lista<>();
        for (Veiculo v : frota.listar()) {
            if (v.getStatus() == StatusVeiculo.MANUTENCAO || v.getStatus() == StatusVeiculo.ALUGADO) continue;
            if (temManutencaoAtiva(v.getPlaca())) continue;
            int km = (int) Math.round(v.getQuilometragemAtual());
            if (km >= limiteKm) {
                PrioridadeManutencao p = PrioridadeManutencao.aPartirDeKm(km, limiteKm);
                Manutencao m = new Manutencao(proximoId(), v.getPlaca(),
                        "Limite de quilometragem atingido (" + km + " km).",
                        TipoManutencao.PREVENTIVA, p, km, LocalDateTime.now(), null);
                registrarSilencioso(m);
                identificados.adicionar(m);
            }
        }
        return identificados;
    }

    // ---- Consultas ----

    public Manutencao buscarPorId(long id) {
        for (Manutencao m : todos) {
            if (m.getId() == id) return m;
        }
        throw new RegraNegocioException("Manutenção não encontrada: " + id);
    }

    public Lista<Manutencao> listarAtivas() {
        Lista<Manutencao> ativas = new Lista<>();
        for (Manutencao m : todos) {
            if (m.estaAtiva()) ativas.adicionar(m);
        }
        return ativas;
    }

    public Lista<Manutencao> listarPorPlaca(String placa) {
        Lista<Manutencao> resultado = new Lista<>();
        if (placa == null) return resultado;
        String alvo = placa.toUpperCase();
        for (Manutencao m : todos) {
            if (m.getPlaca().equalsIgnoreCase(alvo)) resultado.adicionar(m);
        }
        return resultado;
    }

    /** Cópia da fila de prioridade na ordem de atendimento (a frente primeiro). */
    public Lista<Manutencao> listarFilaPrioridade() {
        Lista<Manutencao> copia = new Lista<>();
        for (Manutencao m : filaPrioridade) copia.adicionar(m);
        return copia;
    }

    /** Próxima manutenção da fila de prioridade, sem removê-la. */
    public Manutencao proximoDaFila() {
        exigirFilaNaoVazia();
        return filaPrioridade.consultarFrente();
    }

    /**
     * Inicia o atendimento da próxima manutenção da fila de prioridade.
     * Se o veículo estiver alugado, lança {@link VeiculoIndisponivelException}
     * e a manutenção continua na fila (#6).
     */
    public Manutencao atenderProximo() {
        return iniciar(proximoDaFila().getId());
    }

    // ---- Interno ----

    private void registrar(Manutencao m) {
        todos.adicionar(m);
        filaEspera.enfileirar(m);
        filaPrioridade.enfileirar(m, m.getPrioridade().getNivel());
    }

    private void registrarSilencioso(Manutencao m) {
        todos.adicionar(m);
        filaPrioridade.enfileirar(m, m.getPrioridade().getNivel());
    }

    private void exigirFilaNaoVazia() {
        if (filaPrioridade.estaVazia()) {
            throw new RegraNegocioException("Fila de manutenção vazia.");
        }
    }

    private long proximoId() {
        return proximoId[0]++;
    }

    /**
     * Libera o veículo apenas se ele estiver em MANUTENCAO e sem outra manutenção ativa (#5):
     * volta RESERVADO se houver reserva ativa (A3b), senão DISPONIVEL.
     */
    private void liberarSeNaoHouverOutraAtiva(Manutencao finalizada) {
        if (existeOutraAtiva(finalizada)) return;
        String placa = finalizada.getPlaca();
        if (veiculos.getStatus(placa) == StatusVeiculo.MANUTENCAO) {
            boolean reservado = reservas != null && reservas.existeReservaAtiva(placa);
            veiculos.atualizarStatus(placa, reservado ? StatusVeiculo.RESERVADO : StatusVeiculo.DISPONIVEL);
        }
    }

    private boolean existeOutraAtiva(Manutencao exceto) {
        for (Manutencao m : todos) {
            if (m != exceto && m.estaAtiva() && m.getPlaca().equalsIgnoreCase(exceto.getPlaca())) return true;
        }
        return false;
    }
}
