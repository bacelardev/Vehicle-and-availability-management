package br.edu.ifba.controleveiculos.model;

/**
 * Validação de CPF com dígitos verificadores (RELATORIO_EXCECOES.md #10/#23).
 * Aceita o formato com ou sem pontuação ("529.982.247-25" ou "52998224725").
 */
public final class Cpf {

    private Cpf() {
    }

    /** Remove pontuação e espaços; retorna null se a entrada for null. */
    public static String normalizar(String cpf) {
        return cpf == null ? null : cpf.replaceAll("[.\\-\\s]", "");
    }

    public static boolean valido(String cpf) {
        String d = normalizar(cpf);
        if (d == null || !d.matches("\\d{11}") || d.chars().distinct().count() == 1) return false;
        return digito(d, 9) == d.charAt(9) - '0' && digito(d, 10) == d.charAt(10) - '0';
    }

    /** Retorna o CPF normalizado (só dígitos) ou lança {@link IllegalArgumentException}. */
    public static String exigirValido(String cpf) {
        if (!valido(cpf)) {
            throw new IllegalArgumentException("CPF inválido: " + cpf);
        }
        return normalizar(cpf);
    }

    private static int digito(String d, int tamanho) {
        int soma = 0;
        for (int i = 0; i < tamanho; i++) {
            soma += (d.charAt(i) - '0') * (tamanho + 1 - i);
        }
        int resto = (soma * 10) % 11;
        return resto == 10 ? 0 : resto;
    }
}
