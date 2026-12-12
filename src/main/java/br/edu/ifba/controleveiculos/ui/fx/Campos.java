package br.edu.ifba.controleveiculos.ui.fx;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Validação prévia dos campos das telas. Lança {@link IllegalArgumentException}
 * com mensagem amigável; a validação oficial continua nos serviços.
 */
public final class Campos {

    private Campos() { }

    public static String obrigatorio(String texto, String campo) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("Preencha o campo " + campo + ".");
        }
        return texto.trim();
    }

    public static int inteiro(String texto, String campo) {
        String valor = obrigatorio(texto, campo);
        try {
            return Integer.parseInt(valor);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("O campo " + campo + " deve ser um número inteiro.");
        }
    }

    /** Número decimal; aceita vírgula ("1.234,5") ou ponto ("1234.5") como separador decimal. */
    public static double decimal(String texto, String campo) {
        String valor = obrigatorio(texto, campo);
        if (valor.contains(",")) valor = valor.replace(".", "").replace(',', '.');
        try {
            double numero = Double.parseDouble(valor);
            if (!Double.isFinite(numero)) throw new NumberFormatException();
            return numero;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("O campo " + campo + " deve ser um número.");
        }
    }

    public static <T> T selecionado(T valor, String campo) {
        if (valor == null) throw new IllegalArgumentException("Selecione " + campo + ".");
        return valor;
    }

    /** Junta data e hora cheia (minuto zero). */
    public static LocalDateTime dataHora(LocalDate data, Integer hora, String campo) {
        if (data == null) throw new IllegalArgumentException("Informe a data de " + campo + ".");
        if (hora == null || hora < 0 || hora > 23) {
            throw new IllegalArgumentException("Informe a hora de " + campo + " (0 a 23).");
        }
        return data.atTime(hora, 0);
    }

    /** Período com fim posterior ao início. */
    public static void periodo(LocalDateTime inicio, LocalDateTime fim) {
        if (!fim.isAfter(inicio)) {
            throw new IllegalArgumentException("O fim do período deve ser posterior ao início.");
        }
    }
}
