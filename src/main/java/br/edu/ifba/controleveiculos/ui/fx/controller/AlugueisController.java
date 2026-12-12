package br.edu.ifba.controleveiculos.ui.fx.controller;

import br.edu.ifba.controleveiculos.model.Aluguel;
import br.edu.ifba.controleveiculos.model.DevolucaoResultado;
import br.edu.ifba.controleveiculos.model.Usuario;
import br.edu.ifba.controleveiculos.model.Veiculo;
import br.edu.ifba.controleveiculos.service.AluguelService;
import br.edu.ifba.controleveiculos.service.VeiculoService;
import br.edu.ifba.controleveiculos.ui.fx.*;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.time.LocalDateTime;

/** Abas de retirada, devolução e histórico (AluguelService). */
public class AlugueisController {

    private final AluguelService alugueis;
    private final VeiculoService veiculos;
    private final Sessao sessao;
    private final TratadorErros erros;

    // Retirada
    @FXML private Tab abaRetirada;
    @FXML private ComboBox<String> placaRetirada;
    @FXML private TextField cpfRetirada;
    @FXML private CheckBox comReserva;
    @FXML private CampoDataHora prevista;
    @FXML private Label mensagemRetirada;

    // Devolução
    @FXML private Tab abaDevolucao;
    @FXML private TableView<Aluguel> emAndamento;
    @FXML private TableColumn<Aluguel, String> colAndId;
    @FXML private TableColumn<Aluguel, String> colAndPlaca;
    @FXML private TableColumn<Aluguel, String> colAndCliente;
    @FXML private TableColumn<Aluguel, String> colAndRetirada;
    @FXML private TableColumn<Aluguel, String> colAndPrevista;
    @FXML private TableColumn<Aluguel, String> colAndKm;
    @FXML private TextField kmDevolucao;
    @FXML private TextArea observacoes;
    @FXML private Button botaoDevolver;
    @FXML private Label resultadoKm;
    @FXML private Label resultadoAtraso;
    @FXML private Label resultadoManutencao;

    // Histórico
    @FXML private TableView<Aluguel> historico;
    @FXML private TableColumn<Aluguel, String> colHistId;
    @FXML private TableColumn<Aluguel, String> colHistPlaca;
    @FXML private TableColumn<Aluguel, String> colHistCliente;
    @FXML private TableColumn<Aluguel, String> colHistRetirada;
    @FXML private TableColumn<Aluguel, String> colHistDevolucao;
    @FXML private TableColumn<Aluguel, String> colHistKm;
    @FXML private TableColumn<Aluguel, String> colHistAtraso;
    @FXML private TableColumn<Aluguel, String> colHistObs;
    @FXML private Label totalKm;

    public AlugueisController(AluguelService alugueis, VeiculoService veiculos, Sessao sessao, TratadorErros erros) {
        this.alugueis = alugueis;
        this.veiculos = veiculos;
        this.sessao = sessao;
        this.erros = erros;
    }

    @FXML
    private void initialize() {
        Usuario u = sessao.usuario();
        abaRetirada.setDisable(!PermissoesUi.podeRegistrarRetirada(u));
        abaDevolucao.setDisable(!PermissoesUi.podeRegistrarDevolucao(u));

        prevista.disableProperty().bind(comReserva.selectedProperty());
        prevista.setValor(LocalDateTime.now().plusDays(1).withMinute(0).withSecond(0).withNano(0));

        Tabelas.coluna(colAndId, a -> String.valueOf(a.getId()));
        Tabelas.coluna(colAndPlaca, Aluguel::getPlaca);
        Tabelas.coluna(colAndCliente, a -> Formatos.cpf(a.getClienteId()));
        Tabelas.coluna(colAndRetirada, a -> Formatos.dataHora(a.getDataRetirada()));
        Tabelas.coluna(colAndPrevista, a -> Formatos.dataHora(a.getDataPrevistaDevolucao()));
        Tabelas.coluna(colAndKm, a -> Formatos.km(a.getKmRetirada()));
        Tabelas.vazia(emAndamento, "Nenhum aluguel em andamento.");
        botaoDevolver.disableProperty().bind(emAndamento.getSelectionModel().selectedItemProperty().isNull());
        emAndamento.getSelectionModel().selectedItemProperty().addListener((obs, antigo, novo) -> {
            if (novo != null) kmDevolucao.setText(String.valueOf(novo.getKmRetirada()));
        });

        Tabelas.coluna(colHistId, a -> String.valueOf(a.getId()));
        Tabelas.coluna(colHistPlaca, Aluguel::getPlaca);
        Tabelas.coluna(colHistCliente, a -> Formatos.cpf(a.getClienteId()));
        Tabelas.coluna(colHistRetirada, a -> Formatos.dataHora(a.getDataRetirada()));
        Tabelas.coluna(colHistDevolucao, a -> Formatos.dataHora(a.getDataDevolucao()));
        Tabelas.coluna(colHistKm, a -> Formatos.km(a.calcularKmPercorridos()));
        Tabelas.coluna(colHistAtraso, a -> Formatos.duracao(a.calcularAtraso()));
        Tabelas.coluna(colHistObs, a -> a.getObservacoesDevolucao() == null ? "" : a.getObservacoesDevolucao());
        Tabelas.vazia(historico, "Nenhum aluguel finalizado.");

        recarregar();
    }

    @FXML
    private void registrarRetirada() {
        mensagemRetirada.setText("");
        erros.executar(() -> {
            String p = Campos.selecionado(placaRetirada.getValue(), "a placa");
            String c = Campos.obrigatorio(cpfRetirada.getText(), "CPF");
            LocalDateTime dataPrevista = comReserva.isSelected() ? null : prevista.getValor();
            Aluguel a = alugueis.registrarRetirada(p, c, dataPrevista);
            cpfRetirada.clear();
            recarregar();
            mensagemRetirada.setText("Retirada registrada: aluguel #" + a.getId() + " de " + a.getPlaca()
                    + (a.getReservaId() != null ? " (reserva #" + a.getReservaId() + ")" : "")
                    + ", devolução prevista para " + Formatos.dataHora(a.getDataPrevistaDevolucao()) + ".");
        });
    }

    @FXML
    private void registrarDevolucao() {
        Aluguel selecionado = emAndamento.getSelectionModel().getSelectedItem();
        if (selecionado == null) return;
        erros.executar(() -> {
            int km = Campos.inteiro(kmDevolucao.getText(), "km de devolução");
            if (km < selecionado.getKmRetirada()) {
                throw new IllegalArgumentException("A km de devolução não pode ser menor que a de retirada ("
                        + selecionado.getKmRetirada() + ").");
            }
            String obs = observacoes.getText() == null || observacoes.getText().isBlank() ? null : observacoes.getText();
            DevolucaoResultado r = alugueis.registrarDevolucao(selecionado.getPlaca(), km, obs);
            resultadoKm.setText("Km percorridos: " + Formatos.km(r.getKmPercorridos()));
            resultadoAtraso.setText("Atraso: " + Formatos.duracao(r.getAtraso()));
            resultadoManutencao.setText(r.isEncaminhadoParaManutencao()
                    ? "Veículo encaminhado para manutenção (limite de km atingido)."
                    : "Veículo liberado (" + Formatos.rotulo(veiculos.getStatus(selecionado.getPlaca())) + ").");
            kmDevolucao.clear();
            observacoes.clear();
            recarregar();
        });
    }

    private void recarregar() {
        String atual = placaRetirada.getValue();
        placaRetirada.getItems().clear();
        for (Veiculo v : veiculos.listar()) placaRetirada.getItems().add(v.getPlaca());
        if (atual != null && placaRetirada.getItems().contains(atual)) placaRetirada.setValue(atual);
        emAndamento.setItems(Tabelas.itens(alugueis.listarEmAndamento()));
        historico.setItems(Tabelas.itens(alugueis.consultarHistorico()));
        totalKm.setText("Total percorrido: " + Formatos.km(alugueis.totalKmPercorridos()));
    }
}
