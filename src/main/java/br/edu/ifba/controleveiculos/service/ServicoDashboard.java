package br.edu.ifba.controleveiculos.service;

import br.edu.ifba.controleveiculos.model.Permissao;
import br.edu.ifba.controleveiculos.model.Usuario;

/** Monta indicadores a partir da fonte conectada à frota em memória. */
public class ServicoDashboard {
    private final FonteDadosFrota fonte;

    public ServicoDashboard(FonteDadosFrota fonte) {
        this.fonte = java.util.Objects.requireNonNull(fonte);
    }

    /** Indicadores da frota; exige VER_DASHBOARD ({@link SecurityException} caso contrário). */
    public Indicadores indicadores(Usuario usuario) {
        if (usuario == null || !usuario.temPermissao(Permissao.VER_DASHBOARD)) {
            throw new SecurityException("perfil sem permissão para visualizar o dashboard.");
        }
        return new Indicadores(fonte.totalVeiculos(), fonte.veiculosDisponiveis(), fonte.veiculosReservados(),
                fonte.veiculosAlugados(), fonte.veiculosEmManutencao(), fonte.reservasRealizadas());
    }

    public String montar(Usuario usuario) {
        Indicadores i = indicadores(usuario);
        return "===== DASHBOARD DA FROTA =====\n"
                + "Veículos: " + i.totalVeiculos() + "\n"
                + "Disponíveis: " + i.disponiveis() + "\n"
                + "Reservados: " + i.reservados() + "\n"
                + "Alugados: " + i.alugados() + "\n"
                + "Em manutenção: " + i.emManutencao() + "\n"
                + "Reservas realizadas: " + i.reservasRealizadas();
    }
}
