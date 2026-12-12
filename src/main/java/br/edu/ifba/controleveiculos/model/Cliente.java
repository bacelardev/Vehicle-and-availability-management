package br.edu.ifba.controleveiculos.model;

/**
 * Representa a pessoa que realiza uma reserva ou aluguel
 * (contribuição: entidade da locadora).
 * <p>
 * Valida CPF (dígitos verificadores), CNH (11 dígitos), e-mail e telefone
 * (10 ou 11 dígitos, com DDD) — RELATORIO_EXCECOES.md #23.
 */
public class Cliente {

    private final int id;
    private String nome;
    private String cpf;
    private String telefone;
    private String email;
    private String cnh;

    public Cliente(int id, String nome, String cpf, String telefone, String email, String cnh) {
        this.id = id;
        setNome(nome);
        setCpf(cpf);
        setTelefone(telefone);
        setEmail(email);
        setCnh(cnh);
    }

    public int getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome do cliente é obrigatório.");
        }
        this.nome = nome.trim();
    }

    public String getCpf() {
        return cpf;
    }

    public void setCpf(String cpf) {
        this.cpf = Cpf.exigirValido(cpf);
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        String digitos = somenteDigitos(telefone);
        if (!digitos.matches("\\d{10,11}")) {
            throw new IllegalArgumentException("Telefone inválido (use DDD + número): " + telefone);
        }
        this.telefone = digitos;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (!Email.valido(email)) {
            throw new IllegalArgumentException("E-mail inválido: " + email);
        }
        this.email = email.trim();
    }

    public String getCnh() {
        return cnh;
    }

    public void setCnh(String cnh) {
        String digitos = somenteDigitos(cnh);
        if (!digitos.matches("\\d{11}")) {
            throw new IllegalArgumentException("CNH inválida (11 dígitos): " + cnh);
        }
        this.cnh = digitos;
    }

    private static String somenteDigitos(String valor) {
        return valor == null ? "" : valor.replaceAll("[\\s().\\-]", "");
    }

    @Override
    public String toString() {
        return "Cliente{id=" + id + ", nome=" + nome + ", cpf=" + cpf + "}";
    }
}
