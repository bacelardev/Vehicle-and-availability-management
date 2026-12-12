package br.edu.ifba.controleveiculos.ui.fx;

import br.edu.ifba.controleveiculos.model.Veiculo;

import java.util.Comparator;

/** Critérios de ordenação da frota oferecidos na tela de veículos (VeiculoService.ordenar). */
public enum CriterioOrdenacao {
    PLACA("Placa", Comparator.comparing(Veiculo::getPlaca)),
    MARCA("Marca", Comparator.comparing(Veiculo::getMarca, String.CASE_INSENSITIVE_ORDER)),
    MODELO("Modelo", Comparator.comparing(Veiculo::getModelo, String.CASE_INSENSITIVE_ORDER)),
    ANO("Ano (mais novo primeiro)", Comparator.comparingInt(Veiculo::getAno).reversed()),
    DIARIA("Diária (menor primeiro)", Comparator.comparingDouble(Veiculo::getValorDiaria)),
    KM("Quilometragem (menor primeiro)", Comparator.comparingDouble(Veiculo::getQuilometragemAtual)),
    STATUS("Status", Comparator.comparing(Veiculo::getStatus));

    private final String rotulo;
    private final Comparator<Veiculo> comparador;

    CriterioOrdenacao(String rotulo, Comparator<Veiculo> comparador) {
        this.rotulo = rotulo;
        this.comparador = comparador;
    }

    public Comparator<Veiculo> comparador() { return comparador; }

    @Override
    public String toString() { return rotulo; }
}
