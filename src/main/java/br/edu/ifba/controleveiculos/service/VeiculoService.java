package br.edu.ifba.controleveiculos.service;

import br.edu.ifba.controleveiculos.model.Categoria;
import br.edu.ifba.controleveiculos.model.Permissao;
import br.edu.ifba.controleveiculos.model.Placa;
import br.edu.ifba.controleveiculos.model.StatusVeiculo;
import br.edu.ifba.controleveiculos.model.Usuario;
import br.edu.ifba.controleveiculos.model.Veiculo;
import br.edu.ifba.controleveiculos.structures.Lista;

import java.time.Year;
import java.util.Comparator;

/**
 * Gestão da frota de veículos (Mateus Oliveira de Araujo — US01/US02).
 * <p>
 * Consolida a lógica de cadastro e consulta que estava no antigo
 * {@code GerenciadorFrota} dentro de {@code ManutencaoService}, corrigindo a
 * responsabilidade da classe para refletir seu nome.
 * <p>
 * Regra RN01: não podem existir dois veículos com a mesma placa.
 * Estrutura acadêmica {@link Lista} usada para armazenar os veículos.
 * <p>
 * Operações iniciadas pelo usuário (cadastrar, remover, ordenar) exigem a
 * {@link Permissao} correspondente e lançam {@link SecurityException} (#1).
 */
public class VeiculoService implements VeiculoPort {

    private static final int ANO_MINIMO = 1950;

    private final Lista<Veiculo> veiculos = new Lista<>();
    private long proximoId = 1;

    // ---- VeiculoPort (integração com aluguéis/manutenção) ----

    @Override
    public boolean existe(String placa) {
        return buscarPorPlaca(placa) != null;
    }

    @Override
    public StatusVeiculo getStatus(String placa) {
        return buscarObrigatorio(placa).getStatus();
    }

    @Override
    public int getQuilometragem(String placa) {
        return (int) Math.round(buscarObrigatorio(placa).getQuilometragemAtual());
    }

    @Override
    public void atualizarStatus(String placa, StatusVeiculo novoStatus) {
        buscarObrigatorio(placa).setStatus(novoStatus);
    }

    /**
     * O hodômetro só avança (#8). Como os aluguéis trabalham com km inteiro
     * (ver {@link #getQuilometragem}), a km atual é arredondada ANTES da
     * comparação: nova &lt; atual arredondada lança {@link RegraNegocioException}.
     * Se a nova km for igual ao arredondamento mas menor que o valor fracionário
     * guardado, o valor guardado é mantido (o hodômetro nunca recua).
     */
    @Override
    public void atualizarQuilometragem(String placa, int novaQuilometragem) {
        Veiculo v = buscarObrigatorio(placa);
        if (novaQuilometragem < 0) {
            throw new RegraNegocioException("Quilometragem não pode ser negativa.");
        }
        long atualArredondada = Math.round(v.getQuilometragemAtual());
        if (novaQuilometragem < atualArredondada) {
            throw new RegraNegocioException("A quilometragem não pode diminuir: atual "
                    + atualArredondada + " km, informada " + novaQuilometragem + " km.");
        }
        if (novaQuilometragem > v.getQuilometragemAtual()) {
            v.setQuilometragemAtual(novaQuilometragem);
        }
    }

    // ---- RN01: cadastro com checagem de placa única ----

    public Veiculo cadastrar(Usuario solicitante, String placa, String marca, String modelo, int ano,
                             double valorDiaria, Categoria categoria, int capacidadePassageiros,
                             double quilometragemAtual) {
        Validacao.exigirPermissao(solicitante, Permissao.CADASTRAR_VEICULO);
        if (placa == null || placa.isBlank()) {
            throw new RegraNegocioException("A placa é obrigatória.");
        }
        if (!Placa.valida(placa)) {
            throw new RegraNegocioException("Placa inválida: " + placa
                    + " (use o padrão ABC1234 ou Mercosul ABC1D23).");
        }
        if (marca == null || marca.isBlank()) {
            throw new RegraNegocioException("A marca é obrigatória.");
        }
        if (modelo == null || modelo.isBlank()) {
            throw new RegraNegocioException("O modelo é obrigatório.");
        }
        int anoMaximo = Year.now().getValue() + 1;
        if (ano < ANO_MINIMO || ano > anoMaximo) {
            throw new RegraNegocioException("Ano inválido: " + ano
                    + " (permitido de " + ANO_MINIMO + " a " + anoMaximo + ").");
        }
        if (categoria == null) {
            throw new RegraNegocioException("A categoria é obrigatória.");
        }
        if (capacidadePassageiros <= 0) {
            throw new RegraNegocioException("A capacidade de passageiros deve ser positiva (RN06).");
        }
        if (!Double.isFinite(valorDiaria) || valorDiaria < 0) {
            throw new RegraNegocioException("O valor da diária deve ser um número não negativo.");
        }
        if (!Double.isFinite(quilometragemAtual) || quilometragemAtual < 0) {
            throw new RegraNegocioException("A quilometragem deve ser um número não negativo.");
        }
        String placaNormalizada = placa.trim().toUpperCase();
        // RN01: placa única
        if (existe(placaNormalizada)) {
            throw new RegraNegocioException("Placa já cadastrada: " + placaNormalizada);
        }
        Veiculo v = new Veiculo((int) proximoId++, placaNormalizada, marca, modelo, ano,
                valorDiaria, categoria, capacidadePassageiros, quilometragemAtual);
        veiculos.adicionar(v);
        return v;
    }

    // ---- Consultas (US02) ----

    /** Busca opcional: retorna null quando a placa não existe. */
    public Veiculo buscarPorPlaca(String placa) {
        if (placa == null) return null;
        String alvo = placa.trim().toUpperCase();
        for (Veiculo v : veiculos) {
            if (v.getPlaca().equalsIgnoreCase(alvo)) return v;
        }
        return null;
    }

    /** Busca obrigatória: lança {@link RegraNegocioException} se a placa não existir (#33). */
    public Veiculo buscarObrigatorio(String placa) {
        Veiculo v = buscarPorPlaca(placa);
        if (v == null) {
            throw new RegraNegocioException("Veículo não encontrado: " + placa);
        }
        return v;
    }

    /** Cópia da frota: alterações na lista devolvida não afetam o serviço (#18). */
    public Lista<Veiculo> listar() {
        Lista<Veiculo> copia = new Lista<>();
        veiculos.forEach(copia::adicionar);
        return copia;
    }

    public Lista<Veiculo> consultarPorModelo(String modelo) {
        Lista<Veiculo> resultado = new Lista<>();
        if (modelo == null) return resultado;
        String alvo = modelo.toLowerCase();
        for (Veiculo v : veiculos) {
            if (v.getModelo().toLowerCase().contains(alvo)) resultado.adicionar(v);
        }
        return resultado;
    }

    public Lista<Veiculo> consultarPorCategoria(String nomeCategoria) {
        Lista<Veiculo> resultado = new Lista<>();
        if (nomeCategoria == null) return resultado;
        String alvo = nomeCategoria.toLowerCase();
        for (Veiculo v : veiculos) {
            if (v.getCategoria().getNome().equalsIgnoreCase(alvo)) resultado.adicionar(v);
        }
        return resultado;
    }

    public Lista<Veiculo> consultarDisponiveis() {
        Lista<Veiculo> resultado = new Lista<>();
        for (Veiculo v : veiculos) {
            if (v.estaDisponivel()) resultado.adicionar(v);
        }
        return resultado;
    }

    /** Ordena a frota com o comparador informado (US02); é uma consulta. */
    public void ordenar(Usuario solicitante, Comparator<Veiculo> comparador) {
        Validacao.exigirPermissao(solicitante, Permissao.CONSULTAR_VEICULOS);
        veiculos.ordenar(comparador);
    }

    // ---- Exclusão (US02): só permitida quando o veículo não está em uso ----

    public void removerPorPlaca(Usuario solicitante, String placa) {
        Validacao.exigirPermissao(solicitante, Permissao.EDITAR_VEICULO);
        Veiculo v = buscarObrigatorio(placa);
        if (v.getStatus() != StatusVeiculo.DISPONIVEL) {
            throw new RegraNegocioException(
                    "Não é possível remover o veículo " + placa + ": status " + v.getStatus());
        }
        veiculos.remover(v);
    }

    public int totalVeiculos() {
        return veiculos.tamanho();
    }
}
