package br.edu.ifba.controleveiculos.model;

/**
 * Validação de placa no padrão antigo (ABC1234) e Mercosul (ABC1D23)
 * (RELATORIO_EXCECOES.md #16).
 */
public final class Placa {

    private static final String PADRAO = "[A-Z]{3}[0-9][A-Z0-9][0-9]{2}";

    private Placa() {
    }

    public static boolean valida(String placa) {
        return placa != null && placa.trim().toUpperCase().matches(PADRAO);
    }
}
