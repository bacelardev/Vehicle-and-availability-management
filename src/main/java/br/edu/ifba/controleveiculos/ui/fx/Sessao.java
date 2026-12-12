package br.edu.ifba.controleveiculos.ui.fx;

import br.edu.ifba.controleveiculos.model.Usuario;

import java.util.Objects;

/** Usuário logado na interface gráfica. Única informação compartilhada entre as telas. */
public final class Sessao {

    private Usuario usuario;

    public void entrar(Usuario usuario) {
        this.usuario = Objects.requireNonNull(usuario, "Usuário é obrigatório.");
    }

    public void sair() {
        usuario = null;
    }

    public boolean ativa() {
        return usuario != null;
    }

    /** Usuário logado; {@link IllegalStateException} se ninguém entrou. */
    public Usuario usuario() {
        if (usuario == null) throw new IllegalStateException("Nenhum usuário logado.");
        return usuario;
    }
}
