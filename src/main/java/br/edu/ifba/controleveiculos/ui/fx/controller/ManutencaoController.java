package br.edu.ifba.controleveiculos.ui.fx.controller;

import br.edu.ifba.controleveiculos.model.*;
import br.edu.ifba.controleveiculos.service.ManutencaoService;
import br.edu.ifba.controleveiculos.service.VeiculoService;
import br.edu.ifba.controleveiculos.structures.Lista;
import br.edu.ifba.controleveiculos.ui.fx.*;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;

/** Manutenções ativas, registro, ciclo de vida (iniciar/concluir/cancelar) e fila de prioridade. */
public class ManutencaoController {

    private final ManutencaoService manutencao;
    private final VeiculoService veiculos;
    private final Sessao sessao;
    private final TratadorErros erros;

    @FXML private TableView<Manutencao> ativas;
    @FXML private TableColumn<Manutencao, String> colId;
    @FXML private TableColumn<Manutencao, String> colPlaca;
    @FXML private TableColumn<Manutencao, String> colTipo;
    @FXML private TableColumn<Manutencao, String> colPrioridade;
    @FXML private TableColumn<Manutencao, String> colStatus;
    @FXML private TableColumn<Manutencao, String> colMotivo;
    @FXML private TableColumn<Manutencao, String> colKm;
    @FXML private TableColumn<Manutencao, String> colCadastro;
    @FXML private Node acoes;
    @FXML private Button botaoIniciar;
    @FXML private Button botaoConcluir;
    @FXML private Button botaoCancelar;

    @FXML private Node formulario;
    @FXML private ComboBox<String> placa;
    @FXML private ComboBox<TipoManutencao> tipo;
    @FXML private ComboBox<PrioridadeManutencao> prioridade;
    @FXML private TextField motivo;
    @FXML private TextField km;

    @FXML private Node painelFila;
    @FXML private TableView<Manutencao> fila;
    @FXML private TableColumn<Manutencao, String> colFilaPos;
    @FXML private TableColumn<Manutencao, String> colFilaPlaca;
    @FXML private TableColumn<Manutencao, String> colFilaPrioridade;
    @FXML private TableColumn<Manutencao, String> colFilaMotivo;
    @FXML private Button botaoAtender;
    @FXML private Label mensagem;

    public ManutencaoController(ManutencaoService manutencao, VeiculoService veiculos, Sessao sessao,
                                TratadorErros erros) {
        this.manutencao = manutencao;
        this.veiculos = veiculos;
        this.sessao = sessao;
        this.erros = erros;
    }

    @FXML
    private void initialize() {
        Tabelas.coluna(colId, m -> String.valueOf(m.getId()));
        Tabelas.coluna(colPlaca, Manutencao::getPlaca);
        Tabelas.coluna(colTipo, m -> Formatos.rotulo(m.getTipo()));
        Tabelas.coluna(colPrioridade, m -> Formatos.rotulo(m.getPrioridade()));
        Tabelas.coluna(colStatus, m -> Formatos.rotulo(m.getStatus()));
        Tabelas.coluna(colMotivo, Manutencao::getMotivo);
        Tabelas.coluna(colKm, m -> Formatos.km(m.getKmReferencia()));
        Tabelas.coluna(colCadastro, m -> Formatos.dataHora(m.getDataCadastro()));
        Tabelas.vazia(ativas, "Nenhuma manutenção ativa.");

        Tabelas.coluna(colFilaPos, m -> String.valueOf(fila.getItems().indexOf(m) + 1));
        Tabelas.coluna(colFilaPlaca, Manutencao::getPlaca);
        Tabelas.coluna(colFilaPrioridade, m -> Formatos.rotulo(m.getPrioridade()));
        Tabelas.coluna(colFilaMotivo, Manutencao::getMotivo);
        Tabelas.vazia(fila, "Fila vazia.");

        tipo.getItems().setAll(TipoManutencao.values());
        tipo.getSelectionModel().selectFirst();
        prioridade.getItems().setAll(PrioridadeManutencao.values());
        prioridade.getSelectionModel().select(PrioridadeManutencao.MEDIA);
        placa.valueProperty().addListener((obs, antiga, nova) -> {
            if (nova != null && veiculos.existe(nova)) km.setText(String.valueOf(veiculos.getQuilometragem(nova)));
        });

        Usuario u = sessao.usuario();
        boolean gerencia = PermissoesUi.podeGerenciarManutencao(u);
        mostrar(formulario, gerencia);
        mostrar(acoes, gerencia);
        mostrar(painelFila, PermissoesUi.podeVerFilaManutencao(u));
        botaoAtender.setDisable(!gerencia);

        var selecionada = ativas.getSelectionModel().selectedItemProperty();
        botaoIniciar.disableProperty().bind(selecionada.map(m -> !RegrasAcoes.podeIniciar(m)).orElse(true));
        botaoConcluir.disableProperty().bind(selecionada.map(m -> !RegrasAcoes.podeConcluir(m)).orElse(true));
        botaoCancelar.disableProperty().bind(selecionada.map(m -> !RegrasAcoes.podeCancelar(m)).orElse(true));

        recarregar();
    }

    @FXML
    private void registrar() {
        executar(() -> {
            String p = Campos.selecionado(placa.getValue(), "a placa");
            TipoManutencao t = Campos.selecionado(tipo.getValue(), "o tipo");
            PrioridadeManutencao pr = Campos.selecionado(prioridade.getValue(), "a prioridade");
            String mo = Campos.obrigatorio(motivo.getText(), "motivo");
            int k = Campos.inteiro(km.getText(), "km de referência");
            Manutencao m = manutencao.registrarManutencao(p, mo, t, pr, k, null, null);
            motivo.clear();
            return "Manutenção #" + m.getId() + " registrada para " + m.getPlaca() + " (agendada).";
        });
    }

    @FXML
    private void iniciar() {
        Manutencao m = ativas.getSelectionModel().getSelectedItem();
        if (m != null) executar(() -> "Manutenção #" + manutencao.iniciar(m.getId()).getId() + " iniciada.");
    }

    @FXML
    private void concluir() {
        Manutencao m = ativas.getSelectionModel().getSelectedItem();
        if (m == null) return;
        executar(() -> {
            manutencao.concluir(m.getId());
            return "Manutenção #" + m.getId() + " concluída; veículo " + m.getPlaca() + " "
                    + Formatos.rotulo(veiculos.getStatus(m.getPlaca())).toLowerCase(Formatos.PT_BR) + ".";
        });
    }

    @FXML
    private void cancelar() {
        Manutencao m = ativas.getSelectionModel().getSelectedItem();
        if (m == null) return;
        if (!Dialogos.confirmar("Cancelar manutenção",
                "Cancelar a manutenção #" + m.getId() + " do veículo " + m.getPlaca() + "?")) {
            return;
        }
        executar(() -> {
            manutencao.cancelar(m.getId());
            return "Manutenção #" + m.getId() + " cancelada.";
        });
    }

    @FXML
    private void atenderProximo() {
        executar(() -> {
            Manutencao m = manutencao.atenderProximo();
            return "Atendimento iniciado: manutenção #" + m.getId() + " (" + m.getPlaca() + ").";
        });
    }

    @FXML
    private void identificarNecessidades() {
        executar(() -> {
            int limite = manutencao.getLimiteKmManutencao();
            Lista<Manutencao> novas = manutencao.identificarNecessidades(veiculos, limite);
            return novas.tamanho() + " veículo(s) identificado(s) com " + Formatos.km(limite) + " ou mais.";
        });
    }

    /** Executa a ação, mostra a mensagem de sucesso e atualiza as tabelas. */
    private void executar(java.util.function.Supplier<String> acao) {
        mensagem.setText("");
        erros.executar(() -> mensagem.setText(acao.get()));
        recarregar();
    }

    private void recarregar() {
        ativas.setItems(Tabelas.itens(manutencao.listarAtivas()));
        fila.setItems(Tabelas.itens(manutencao.listarFilaPrioridade()));
        String atual = placa.getValue();
        placa.getItems().clear();
        for (Veiculo v : veiculos.listar()) placa.getItems().add(v.getPlaca());
        if (atual != null && placa.getItems().contains(atual)) placa.setValue(atual);
    }

    private static void mostrar(Node no, boolean visivel) {
        no.setVisible(visivel);
        no.setManaged(visivel);
    }
}
