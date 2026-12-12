package br.edu.ifba.controleveiculos.ui.fx;

import br.edu.ifba.controleveiculos.service.RegraNegocioException;
import br.edu.ifba.controleveiculos.service.VeiculoIndisponivelException;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.UndeclaredThrowableException;

/** Traduz exceções em mensagens para o usuário (sem depender de JavaFX, para ser testável). */
public final class ClassificadorErros {

    /** Gravidade da mensagem; o {@link TratadorErros} escolhe o tipo de Alert. */
    public enum Tipo { AVISO, VALIDACAO, PERMISSAO, ERRO_INESPERADO }

    public record Mensagem(Tipo tipo, String titulo, String texto) { }

    private ClassificadorErros() { }

    public static Mensagem classificar(Throwable erro) {
        Throwable e = causaReal(erro);
        String texto = e.getMessage() == null || e.getMessage().isBlank()
                ? "Sem detalhes adicionais." : e.getMessage();
        if (e instanceof VeiculoIndisponivelException) {
            return new Mensagem(Tipo.AVISO, "Veículo indisponível", texto);
        }
        if (e instanceof RegraNegocioException) {
            return new Mensagem(Tipo.AVISO, "Operação não realizada", texto);
        }
        if (e instanceof IllegalArgumentException) {
            return new Mensagem(Tipo.VALIDACAO, "Dados inválidos", texto);
        }
        if (e instanceof IllegalStateException) {
            return new Mensagem(Tipo.VALIDACAO, "Operação não permitida", texto);
        }
        if (e instanceof SecurityException) {
            return new Mensagem(Tipo.PERMISSAO, "Sem permissão", texto);
        }
        return new Mensagem(Tipo.ERRO_INESPERADO, "Erro inesperado",
                e.getClass().getSimpleName() + ": " + texto);
    }

    /**
     * Remove os invólucros de reflexão: o FXMLLoader embrulha exceções dos
     * handlers {@code onAction} em RuntimeException(InvocationTargetException).
     */
    static Throwable causaReal(Throwable erro) {
        Throwable atual = erro;
        while (atual.getCause() != null && atual.getCause() != atual) {
            boolean envoltorio = atual instanceof InvocationTargetException
                    || atual instanceof UndeclaredThrowableException
                    || (atual.getClass() == RuntimeException.class
                        && atual.getCause() instanceof InvocationTargetException);
            if (!envoltorio) break;
            atual = atual.getCause();
        }
        return atual;
    }
}
