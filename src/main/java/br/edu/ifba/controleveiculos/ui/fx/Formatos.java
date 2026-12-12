package br.edu.ifba.controleveiculos.ui.fx;

import java.text.NumberFormat;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Formatação pt-BR usada pelas telas (datas, moeda, km, duração, CPF e rótulos de enum). */
public final class Formatos {

    public static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    public static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", PT_BR);
    public static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy", PT_BR);
    private static final String VAZIO = "—";

    private Formatos() { }

    public static String dataHora(LocalDateTime valor) {
        return valor == null ? VAZIO : DATA_HORA.format(valor);
    }

    public static String data(LocalDate valor) {
        return valor == null ? VAZIO : DATA.format(valor);
    }

    /** Valor monetário em reais, ex.: "R$ 1.234,50". */
    public static String moeda(double valor) {
        return NumberFormat.getCurrencyInstance(PT_BR).format(valor);
    }

    /** Quilometragem arredondada com separador de milhar, ex.: "12.345 km". */
    public static String km(double valor) {
        return NumberFormat.getIntegerInstance(PT_BR).format(Math.round(valor)) + " km";
    }

    /** Duração por extenso, ex.: "1 dia, 2 h e 5 min"; nula, zero ou negativa vira "sem atraso". */
    public static String duracao(Duration valor) {
        if (valor == null || valor.isZero() || valor.isNegative()) return "sem atraso";
        List<String> partes = new ArrayList<>();
        long dias = valor.toDays();
        int horas = valor.toHoursPart();
        int minutos = valor.toMinutesPart();
        if (dias > 0) partes.add(dias + (dias == 1 ? " dia" : " dias"));
        if (horas > 0) partes.add(horas + " h");
        if (minutos > 0) partes.add(minutos + " min");
        if (partes.isEmpty()) return "menos de 1 min";
        if (partes.size() == 1) return partes.get(0);
        return String.join(", ", partes.subList(0, partes.size() - 1)) + " e " + partes.get(partes.size() - 1);
    }

    /** CPF com máscara (000.000.000-00); valores fora do padrão voltam sem alteração. */
    public static String cpf(String digitos) {
        if (digitos == null || !digitos.matches("\\d{11}")) return digitos == null ? VAZIO : digitos;
        return digitos.substring(0, 3) + "." + digitos.substring(3, 6) + "." + digitos.substring(6, 9)
                + "-" + digitos.substring(9);
    }

    /** Rótulo legível de uma constante de enum, ex.: EM_ANDAMENTO → "Em andamento". */
    public static String rotulo(Enum<?> valor) {
        if (valor == null) return VAZIO;
        return switch (valor.name()) {
            case "DISPONIVEL" -> "Disponível";
            case "MANUTENCAO" -> "Em manutenção";
            case "CONCLUIDA" -> "Concluída";
            case "MEDIA" -> "Média";
            case "ADMINISTRADOR" -> "Administrador";
            default -> {
                String texto = valor.name().toLowerCase(PT_BR).replace('_', ' ');
                yield Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
            }
        };
    }
}
