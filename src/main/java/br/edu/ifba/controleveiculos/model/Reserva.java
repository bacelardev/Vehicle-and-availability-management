package br.edu.ifba.controleveiculos.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Representa a solicitação de um veículo para determinado período
 * (contribuição de Guilherme — disponibilidade/reservas).
 * <p>
 * A referência ao veículo se dá pela placa e ao cliente pelo CPF, mantendo
 * consistência com {@link Aluguel}.
 */
public class Reserva {

    private final long id;
    private final String placa;
    private final String clienteId;     // CPF do cliente
    private final LocalDateTime dataInicio;
    private final LocalDateTime dataFim;
    private final LocalDateTime dataCriacao;
    private StatusReserva status;

    public Reserva(long id, String placa, String clienteId,
                   LocalDateTime dataInicio, LocalDateTime dataFim) {
        this.id = id;
        this.placa = exigirTexto(placa, "Placa é obrigatória.").toUpperCase();
        this.clienteId = exigirTexto(clienteId, "Cliente é obrigatório.");
        this.dataInicio = Objects.requireNonNull(dataInicio, "Data início é obrigatória.");
        this.dataFim = Objects.requireNonNull(dataFim, "Data fim é obrigatória.");
        if (!dataFim.isAfter(dataInicio)) {
            throw new IllegalArgumentException("A data de fim deve ser posterior ao início.");
        }
        this.dataCriacao = LocalDateTime.now();
        this.status = StatusReserva.ATIVA;
    }

    public long getId() {
        return id;
    }

    public String getPlaca() {
        return placa;
    }

    public String getClienteId() {
        return clienteId;
    }

    public LocalDateTime getDataInicio() {
        return dataInicio;
    }

    public LocalDateTime getDataFim() {
        return dataFim;
    }

    public LocalDateTime getDataCriacao() {
        return dataCriacao;
    }

    public StatusReserva getStatus() {
        return status;
    }

    /**
     * Só uma reserva ATIVA pode mudar de status, e apenas para UTILIZADA ou
     * CANCELADA (#14).
     */
    public void setStatus(StatusReserva status) {
        Objects.requireNonNull(status, "Status da reserva é obrigatório.");
        if (this.status != StatusReserva.ATIVA || status == StatusReserva.ATIVA) {
            throw new IllegalStateException("Transição inválida da reserva " + id + ": "
                    + this.status + " -> " + status + ".");
        }
        this.status = status;
    }

    /** True se este período se sobrepõe ao período informado (RN02). */
    public boolean sobreponAoIntervalo(LocalDateTime inicio, LocalDateTime fim) {
        Objects.requireNonNull(inicio, "Início do período é obrigatório.");
        Objects.requireNonNull(fim, "Fim do período é obrigatório.");
        return dataInicio.isBefore(fim) && inicio.isBefore(dataFim);
    }

    /** True se esta reserva ainda está vigente (não cancelada/utilizada) no momento. */
    public boolean estaAtiva() {
        return status == StatusReserva.ATIVA;
    }

    private static String exigirTexto(String valor, String mensagem) {
        Objects.requireNonNull(valor, mensagem);
        if (valor.isBlank()) throw new IllegalArgumentException(mensagem);
        return valor.trim();
    }

    @Override
    public String toString() {
        return "Reserva{id=" + id +
                ", placa=" + placa +
                ", cliente=" + clienteId +
                ", de=" + dataInicio +
                ", até=" + dataFim +
                ", status=" + status + "}";
    }
}
