package br.edu.ifba.controleveiculos.ui.fx.controller;

import br.edu.ifba.controleveiculos.model.Reserva;
import br.edu.ifba.controleveiculos.model.Veiculo;
import br.edu.ifba.controleveiculos.service.ReservaService;
import br.edu.ifba.controleveiculos.service.VeiculoService;
import br.edu.ifba.controleveiculos.ui.fx.*;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.time.LocalDateTime;

/** Reservar (CPF, placa, período), listar com status e cancelar a selecionada. */
public class ReservasController {

    private final ReservaService reservas;
    private final VeiculoService veiculos;
    private final TratadorErros erros;

    @FXML private TextField cpf;
    @FXML private ComboBox<String> placa;
    @FXML private CampoDataHora inicio;
    @FXML private CampoDataHora fim;
    @FXML private TableView<Reserva> tabela;
    @FXML private TableColumn<Reserva, String> colId;
    @FXML private TableColumn<Reserva, String> colPlaca;
    @FXML private TableColumn<Reserva, String> colCliente;
    @FXML private TableColumn<Reserva, String> colInicio;
    @FXML private TableColumn<Reserva, String> colFim;
    @FXML private TableColumn<Reserva, String> colStatus;
    @FXML private Button botaoCancelar;
    @FXML private Label mensagem;

    public ReservasController(ReservaService reservas, VeiculoService veiculos, TratadorErros erros) {
        this.reservas = reservas;
        this.veiculos = veiculos;
        this.erros = erros;
    }

    @FXML
    private void initialize() {
        Tabelas.coluna(colId, r -> String.valueOf(r.getId()));
        Tabelas.coluna(colPlaca, Reserva::getPlaca);
        Tabelas.coluna(colCliente, r -> Formatos.cpf(r.getClienteId()));
        Tabelas.coluna(colInicio, r -> Formatos.dataHora(r.getDataInicio()));
        Tabelas.coluna(colFim, r -> Formatos.dataHora(r.getDataFim()));
        Tabelas.coluna(colStatus, r -> Formatos.rotulo(r.getStatus()));
        Tabelas.vazia(tabela, "Nenhuma reserva registrada.");
        botaoCancelar.disableProperty().bind(tabela.getSelectionModel().selectedItemProperty()
                .map(r -> !RegrasAcoes.podeCancelar(r)).orElse(true));
        LocalDateTime amanha = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
        inicio.setValor(amanha);
        fim.setValor(amanha.plusDays(1));
        recarregar();
    }

    @FXML
    private void reservar() {
        mensagem.setText("");
        erros.executar(() -> {
            String c = Campos.obrigatorio(cpf.getText(), "CPF");
            String p = Campos.selecionado(placa.getValue(), "a placa");
            LocalDateTime i = inicio.getValor();
            LocalDateTime f = fim.getValor();
            Campos.periodo(i, f);
            Reserva r = reservas.reservar(p, c, i, f);
            cpf.clear();
            recarregar();
            mensagem.setText("Reserva #" + r.getId() + " criada para " + r.getPlaca() + ".");
        });
    }

    @FXML
    private void cancelar() {
        Reserva r = tabela.getSelectionModel().getSelectedItem();
        if (r == null) return;
        if (!Dialogos.confirmar("Cancelar reserva", "Cancelar a reserva #" + r.getId() + " do veículo "
                + r.getPlaca() + " (" + Formatos.dataHora(r.getDataInicio()) + ")?")) {
            return;
        }
        erros.executar(() -> {
            reservas.cancelar(r.getId());
            recarregar();
            mensagem.setText("Reserva #" + r.getId() + " cancelada.");
        });
    }

    private void recarregar() {
        tabela.setItems(Tabelas.itens(reservas.listar()));
        String atual = placa.getValue();
        placa.getItems().clear();
        for (Veiculo v : veiculos.listar()) placa.getItems().add(v.getPlaca());
        if (atual != null && placa.getItems().contains(atual)) placa.setValue(atual);
    }
}
