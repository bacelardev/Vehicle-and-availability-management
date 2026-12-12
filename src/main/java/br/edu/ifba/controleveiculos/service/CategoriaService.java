package br.edu.ifba.controleveiculos.service;

import br.edu.ifba.controleveiculos.model.Categoria;
import br.edu.ifba.controleveiculos.structures.Lista;

import java.util.Comparator;

/**
 * Gestão de categorias de veículos.
 * <p>
 * As categorias são referenciadas pelos veículos da frota; esta service mantém
 * o registro em memória usando a estrutura acadêmica {@link Lista}.
 */
public class CategoriaService {

    private final Lista<Categoria> categorias = new Lista<>();
    private long proximoId = 1;

    public Categoria cadastrar(String nome, String descricao) {
        if (nome == null || nome.isBlank()) {
            throw new RegraNegocioException("O nome da categoria é obrigatório.");
        }
        // #21: nomes únicos, sem diferenciar maiúsculas
        if (buscarPorNome(nome) != null) {
            throw new RegraNegocioException("Categoria já cadastrada: " + nome.trim());
        }
        Categoria categoria = new Categoria((int) proximoId++, nome.trim(),
                descricao == null ? "" : descricao.trim());
        categorias.adicionar(categoria);
        return categoria;
    }

    /** Busca obrigatória: lança {@link RegraNegocioException} se o id não existir (#33). */
    public Categoria buscarPorId(int id) {
        for (Categoria c : categorias) {
            if (c.getId() == id) return c;
        }
        throw new RegraNegocioException("Categoria não encontrada: " + id);
    }

    /** Busca opcional por nome: retorna null quando não existe (usada para checar duplicidade). */
    public Categoria buscarPorNome(String nome) {
        if (nome == null) return null;
        for (Categoria c : categorias) {
            if (c.getNome().equalsIgnoreCase(nome.trim())) return c;
        }
        return null;
    }

    public void listar() {
        if (categorias.vazia()) {
            System.out.println("Nenhuma categoria cadastrada.");
            return;
        }
        for (Categoria c : categorias) {
            System.out.println(c);
        }
    }

    /** Cópia das categorias cadastradas (usada pela GUI; o console usa {@link #listar()}). */
    public Lista<Categoria> listarTodas() {
        Lista<Categoria> copia = new Lista<>();
        categorias.forEach(copia::adicionar);
        return copia;
    }

    public boolean existeAlguma() {
        return !categorias.vazia();
    }
}
