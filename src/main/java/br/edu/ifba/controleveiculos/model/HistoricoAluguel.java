package br.edu.ifba.controleveiculos.model;

import br.edu.ifba.controleveiculos.structures.Lista;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Histórico de aluguéis finalizados.
 * <p>
 * Armazenamento interno feito com a estrutura acadêmica {@link Lista}
 * (contribuição de Mateus Almeida — US06). Consultas retornam visões em
 * {@link List} para consumo da UI e dos testes.
 */
public class HistoricoAluguel {

    private final Lista<Aluguel> registros = new Lista<>();

    /** Só aluguéis finalizados entram no histórico (#26). */
    public void registrar(Aluguel aluguel) {
        java.util.Objects.requireNonNull(aluguel, "Aluguel é obrigatório.");
        if (aluguel.estaEmAndamento()) {
            throw new IllegalStateException("Só aluguéis finalizados podem ser registrados no histórico.");
        }
        registros.adicionar(aluguel);
    }

    /**
     * Copia os registros iterando a lista (C1): {@code Lista.toArray()} devolve
     * um {@code Object[]} e não pode ser atribuído a {@code Aluguel[]}.
     */
    public List<Aluguel> listarTodos() {
        List<Aluguel> copia = new ArrayList<>();
        for (Aluguel a : registros) copia.add(a);
        return copia;
    }

    public List<Aluguel> listarMaisRecentesPrimeiro() {
        List<Aluguel> copia = listarTodos();
        copia.sort(Comparator.comparing(Aluguel::getDataDevolucao).reversed());
        return copia;
    }

    public List<Aluguel> consultarPorPlaca(String placa) {
        List<Aluguel> resultado = new ArrayList<>();
        for (Aluguel a : registros) {
            if (a.getPlaca().equalsIgnoreCase(placa)) {
                resultado.add(a);
            }
        }
        return resultado;
    }

    public List<Aluguel> consultarPorCliente(String clienteId) {
        List<Aluguel> resultado = new ArrayList<>();
        for (Aluguel a : registros) {
            if (a.getClienteId().equals(clienteId)) {
                resultado.add(a);
            }
        }
        return resultado;
    }

    /** Soma dos km percorridos por um veículo em todos os aluguéis finalizados. */
    public int totalKmPercorridos(String placa) {
        int total = 0;
        for (Aluguel a : consultarPorPlaca(placa)) {
            total += a.calcularKmPercorridos();
        }
        return total;
    }

    public boolean estaVazio() {
        return registros.vazia();
    }
}
