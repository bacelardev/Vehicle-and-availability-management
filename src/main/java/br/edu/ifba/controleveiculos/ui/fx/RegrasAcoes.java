package br.edu.ifba.controleveiculos.ui.fx;

import br.edu.ifba.controleveiculos.model.*;

/**
 * Habilita botões conforme o status da linha selecionada. É só conveniência
 * visual: os serviços continuam rejeitando transições inválidas.
 */
public final class RegrasAcoes {

    private RegrasAcoes() { }

    public static boolean podeIniciar(Manutencao m) {
        return m != null && m.getStatus() == StatusManutencao.AGENDADA;
    }

    public static boolean podeConcluir(Manutencao m) {
        return m != null && m.getStatus() == StatusManutencao.EM_ANDAMENTO;
    }

    public static boolean podeCancelar(Manutencao m) {
        return m != null && m.estaAtiva();
    }

    public static boolean podeCancelar(Reserva r) {
        return r != null && r.getStatus() == StatusReserva.ATIVA;
    }

    /** O serviço só remove veículos DISPONIVEL. */
    public static boolean podeRemover(Veiculo v) {
        return v != null && v.getStatus() == StatusVeiculo.DISPONIVEL;
    }

    public static boolean podeAlterar(Usuario alvo) {
        return alvo != null && alvo.isAtivo();
    }

    /** Ninguém remove (desativa) a si mesmo; usuário já desativado não tem o que remover. */
    public static boolean podeRemover(Usuario alvo, Usuario logado) {
        return alvo != null && logado != null && alvo.isAtivo() && alvo.getId() != logado.getId();
    }
}
