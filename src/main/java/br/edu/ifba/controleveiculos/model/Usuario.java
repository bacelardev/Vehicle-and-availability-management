package br.edu.ifba.controleveiculos.model;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Usuário do sistema com autenticação baseada em senha
 * (contribuição de Henrique Barbosa Ferrão — US09).
 * <p>
 * A senha nunca é armazenada em texto claro: é derivada via
 * PBKDF2-HMAC-SHA256 com salt aleatório.
 */
public class Usuario {

    private final int id;
    private String nome;
    private String email;
    private String senhaHash;
    private static final SecureRandom ALEATORIO = new SecureRandom();
    private static final int ITERACOES = 120_000;
    private PerfilUsuario perfil;
    private boolean ativo;

    public Usuario(int id, String nome, String email, String senha, PerfilUsuario perfil) {
        this.id = id;
        setNome(nome);
        setEmail(email);
        setPerfil(perfil);
        this.senhaHash = gerarHash(senha);
        this.ativo = true;
    }

    private static String gerarHash(String senha) {
        if (senha == null || senha.length() < 6) {
            throw new IllegalArgumentException("A senha deve ter pelo menos 6 caracteres.");
        }
        byte[] salt = new byte[16];
        ALEATORIO.nextBytes(salt);
        byte[] hash = derivar(senha, salt);
        return Base64.getEncoder().encodeToString(salt) + ":" + Base64.getEncoder().encodeToString(hash);
    }

    private static byte[] derivar(String senha, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(senha.toCharArray(), salt, ITERACOES, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (java.security.GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao processar senha.", e);
        } finally {
            spec.clearPassword();
        }
    }

    private boolean verificarSenha(String senha) {
        if (senha == null) return false;
        String[] partes = senhaHash.split(":", 2);
        byte[] salt = Base64.getDecoder().decode(partes[0]);
        byte[] esperado = Base64.getDecoder().decode(partes[1]);
        return MessageDigest.isEqual(esperado, derivar(senha, salt));
    }

    public boolean autenticar(String email, String senha) {
        return ativo && email != null && this.email.equalsIgnoreCase(email.trim()) && verificarSenha(senha);
    }

    public boolean temPermissao(Permissao permissao) {
        return ativo && perfil.temPermissao(permissao);
    }

    public void desativar() {
        this.ativo = false;
    }

    public int getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    /** Nome obrigatório (#19). */
    public void setNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome é obrigatório.");
        }
        this.nome = nome.trim();
    }

    public String getEmail() {
        return email;
    }

    /** E-mail obrigatório (#19); o formato é validado em ServicoUsuario. */
    public void setEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("O e-mail é obrigatório.");
        }
        this.email = email.trim();
    }

    public void setSenha(String senha) {
        this.senhaHash = gerarHash(senha);
    }

    public PerfilUsuario getPerfil() {
        return perfil;
    }

    /** Perfil obrigatório (#19). */
    public void setPerfil(PerfilUsuario perfil) {
        this.perfil = java.util.Objects.requireNonNull(perfil, "O perfil é obrigatório.");
    }

    public boolean isAtivo() {
        return ativo;
    }

    @Override
    public String toString() {
        return String.format("%-3d | %-20s | %-28s | %-13s | %s",
                id, nome, email, perfil, ativo ? "ATIVO" : "INATIVO");
    }
}
