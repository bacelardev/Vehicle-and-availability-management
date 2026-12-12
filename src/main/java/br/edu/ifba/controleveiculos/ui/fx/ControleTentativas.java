package br.edu.ifba.controleveiculos.ui.fx;

/** Conta as falhas de login, como o {@code MenuLogin} do console (3 tentativas). */
public final class ControleTentativas {

    public static final int MAXIMO_PADRAO = 3;

    private final int maximo;
    private int falhas;

    public ControleTentativas(int maximo) {
        if (maximo <= 0) throw new IllegalArgumentException("O máximo de tentativas deve ser positivo.");
        this.maximo = maximo;
    }

    /** Registra uma falha e informa se as tentativas acabaram. */
    public boolean registrarFalha() {
        if (falhas < maximo) falhas++;
        return esgotadas();
    }

    public boolean esgotadas() { return falhas >= maximo; }

    public int falhas() { return falhas; }

    public int maximo() { return maximo; }

    public String mensagemFalha() {
        if (esgotadas()) return "Número máximo de tentativas atingido. O programa será encerrado.";
        return "E-mail ou senha inválidos, ou usuário desativado. (tentativa " + falhas + "/" + maximo + ")";
    }
}
