package br.edu.ifba.controleveiculos.model;

/**
 * Classifica os veículos de acordo com suas características
 * (contribuição de Mateus Oliveira de Araujo — US01/US02).
 */
public class Categoria {

    private final int id;
    private String nome;
    private String descricao;

    public Categoria(int id, String nome, String descricao) {
        this.id = id;
        setNome(nome);
        setDescricao(descricao);
    }

    public int getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getDescricao() {
        return descricao;
    }

    /** O nome é obrigatório (#22). */
    public void setNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome da categoria é obrigatório.");
        }
        this.nome = nome.trim();
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao == null ? "" : descricao.trim();
    }

    @Override
    public String toString() {
        return "Categoria: " + nome + " | Descrição: " + descricao;
    }
}
