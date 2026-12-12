package br.edu.ifba.controleveiculos.service;

/** Números do dashboard da frota, sem formatação (usados pela GUI). */
public record Indicadores(int totalVeiculos, int disponiveis, int reservados, int alugados,
                          int emManutencao, int reservasRealizadas) {
}
