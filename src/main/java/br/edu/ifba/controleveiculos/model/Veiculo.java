package br.edu.ifba.controleveiculos.model;

import java.util.Objects;

/**
 * Representa cada veículo pertencente à frota da locadora
 * (contribuição de Mateus Oliveira de Araujo — US01/US02).
 * <p>
 * O status segue o enum {@link StatusVeiculo} (RN05), consolidado à medida que
 * os módulos de aluguéis e manutenção também o utilizam.
 */
public class Veiculo {

    private final int id;
    private final String placa;
    private String marca;
    private String modelo;
    private int ano;
    private double valorDiaria;
    private Categoria categoria;
    private int capacidadePassageiros;
    private double quilometragemAtual;
    private StatusVeiculo status;

    public Veiculo(int id, String placa, String marca, String modelo, int ano,
                   double valorDiaria, Categoria categoria, int capacidadePassageiros,
                   double quilometragemAtual) {
        this.id = id;
        this.placa = exigirTexto(placa, "Placa é obrigatória.").toUpperCase();
        setMarca(marca);
        setModelo(modelo);
        setAno(ano);
        setValorDiaria(valorDiaria);
        setCategoria(categoria);
        setCapacidadePassageiros(capacidadePassageiros);
        this.quilometragemAtual = exigirNaoNegativo(quilometragemAtual, "A quilometragem");
        this.status = StatusVeiculo.DISPONIVEL;
    }

    public int getId() {
        return id;
    }

    public String getPlaca() {
        return placa;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        this.marca = exigirTexto(marca, "A marca é obrigatória.");
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = exigirTexto(modelo, "O modelo é obrigatório.");
    }

    public int getAno() {
        return ano;
    }

    public void setAno(int ano) {
        if (ano <= 0) {
            throw new IllegalArgumentException("O ano deve ser positivo.");
        }
        this.ano = ano;
    }

    public double getValorDiaria() {
        return valorDiaria;
    }

    public void setValorDiaria(double valorDiaria) {
        this.valorDiaria = exigirNaoNegativo(valorDiaria, "O valor da diária");
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = Objects.requireNonNull(categoria, "A categoria é obrigatória.");
    }

    public int getCapacidadePassageiros() {
        return capacidadePassageiros;
    }

    public void setCapacidadePassageiros(int capacidadePassageiros) {
        if (capacidadePassageiros <= 0) {
            throw new IllegalArgumentException("A capacidade de passageiros deve ser positiva (RN06).");
        }
        this.capacidadePassageiros = capacidadePassageiros;
    }

    public double getQuilometragemAtual() {
        return quilometragemAtual;
    }

    /**
     * O hodômetro só avança (#8). A fração de km é tolerada porque aluguéis
     * registram a quilometragem como inteiro arredondado.
     */
    public void setQuilometragemAtual(double quilometragemAtual) {
        exigirNaoNegativo(quilometragemAtual, "A quilometragem");
        if (quilometragemAtual < Math.floor(this.quilometragemAtual)) {
            throw new IllegalArgumentException("A quilometragem não pode diminuir (atual: "
                    + this.quilometragemAtual + " km).");
        }
        this.quilometragemAtual = quilometragemAtual;
    }

    public StatusVeiculo getStatus() {
        return status;
    }

    /**
     * Altera o status respeitando as transições válidas (#14, RN03/RN05):
     * um veículo em MANUTENCAO não pode ser alugado e um veículo ALUGADO não
     * pode ser alugado de novo.
     */
    public void setStatus(StatusVeiculo novo) {
        Objects.requireNonNull(novo, "Status é obrigatório.");
        boolean invalida = novo == StatusVeiculo.ALUGADO
                && (status == StatusVeiculo.MANUTENCAO || status == StatusVeiculo.ALUGADO);
        if (invalida) {
            throw new IllegalStateException("Transição de status inválida para o veículo "
                    + placa + ": " + status + " -> " + novo + ".");
        }
        this.status = novo;
    }

    public boolean estaDisponivel() {
        return status == StatusVeiculo.DISPONIVEL;
    }

    public boolean estaReservado() {
        return status == StatusVeiculo.RESERVADO;
    }

    public boolean estaAlugado() {
        return status == StatusVeiculo.ALUGADO;
    }

    public boolean estaEmManutencao() {
        return status == StatusVeiculo.MANUTENCAO;
    }

    private static String exigirTexto(String valor, String mensagem) {
        Objects.requireNonNull(valor, mensagem);
        if (valor.isBlank()) throw new IllegalArgumentException(mensagem);
        return valor.trim();
    }

    private static double exigirNaoNegativo(double valor, String campo) {
        if (!Double.isFinite(valor) || valor < 0) {
            throw new IllegalArgumentException(campo + " deve ser um número finito e não negativo.");
        }
        return valor;
    }

    @Override
    public String toString() {
        return "ID: " + id +
                "\nModelo: " + modelo +
                "\nMarca: " + marca +
                "\nPlaca: " + placa +
                "\nAno: " + ano +
                "\nDiária: R$ " + String.format("%.2f", valorDiaria) +
                "\nCategoria: " + categoria.getNome() +
                "\nCapacidade: " + capacidadePassageiros + " passageiros" +
                "\nQuilometragem: " + quilometragemAtual + " km" +
                "\nStatus: " + status;
    }
}
