package br.edu.ifba.controleveiculos.model;

/** Validação de formato de e-mail (RELATORIO_EXCECOES.md #20/#23). */
public final class Email {

    private static final String PADRAO = "^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$";

    private Email() {
    }

    public static boolean valido(String email) {
        return email != null && email.trim().matches(PADRAO);
    }
}
