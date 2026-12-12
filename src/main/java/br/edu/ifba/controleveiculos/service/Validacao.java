package br.edu.ifba.controleveiculos.service;

import br.edu.ifba.controleveiculos.model.Permissao;
import br.edu.ifba.controleveiculos.model.Usuario;

/** Verificações comuns aos serviços (permissão e argumentos obrigatórios). */
final class Validacao {

    private Validacao() {
    }

    /** Mesmo padrão do ServicoUsuario: sem permissão, {@link SecurityException} (#1). */
    static void exigirPermissao(Usuario solicitante, Permissao permissao) {
        if (solicitante == null || !solicitante.temPermissao(permissao)) {
            throw new SecurityException("Usuário sem permissão para esta operação (" + permissao + ").");
        }
    }

    /** Argumento obrigatório ausente vira {@link IllegalArgumentException} (#34). */
    static void exigirArgumento(Object valor, String nome) {
        if (valor == null) {
            throw new IllegalArgumentException(nome + " é obrigatório.");
        }
    }
}
