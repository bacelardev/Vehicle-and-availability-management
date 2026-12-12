package br.edu.ifba.controleveiculos.ui.fx;

/** Telas do menu lateral e os arquivos FXML correspondentes. */
public enum Tela {
    DASHBOARD("Dashboard", "dashboard.fxml"),
    VEICULOS("Veículos", "veiculos.fxml"),
    DISPONIBILIDADE("Disponibilidade", "disponibilidade.fxml"),
    RESERVAS("Reservas", "reservas.fxml"),
    ALUGUEIS("Aluguéis", "alugueis.fxml"),
    MANUTENCAO("Manutenção", "manutencao.fxml"),
    USUARIOS("Usuários", "usuarios.fxml");

    private final String titulo;
    private final String fxml;

    Tela(String titulo, String fxml) {
        this.titulo = titulo;
        this.fxml = fxml;
    }

    public String titulo() { return titulo; }

    public String fxml() { return fxml; }
}
