package br.edu.ifba.controleveiculos.ui.fx.controller;

import br.edu.ifba.controleveiculos.model.Veiculo;
import br.edu.ifba.controleveiculos.service.DisponibilidadeService;
import br.edu.ifba.controleveiculos.ui.fx.*;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.time.LocalDateTime;

/** Consulta de veículos livres num período (DisponibilidadeService.listarDisponiveis). */
public class DisponibilidadeController {

    private final DisponibilidadeService disponibilidade;
    private final TratadorErros erros;

    @FXML private CampoDataHora inicio;
    @FXML private CampoDataHora fim;
    @FXML private TableView<Veiculo> tabela;
    @FXML private TableColumn<Veiculo, String> colPlaca;
    @FXML private TableColumn<Veiculo, String> colMarca;
    @FXML private TableColumn<Veiculo, String> colModelo;
    @FXML private TableColumn<Veiculo, String> colCategoria;
    @FXML private TableColumn<Veiculo, String> colPassageiros;
    @FXML private TableColumn<Veiculo, String> colDiaria;
    @FXML private Label resumo;

    public DisponibilidadeController(DisponibilidadeService disponibilidade, TratadorErros erros) {
        this.disponibilidade = disponibilidade;
        this.erros = erros;
    }

    @FXML
    private void initialize() {
        Tabelas.coluna(colPlaca, Veiculo::getPlaca);
        Tabelas.coluna(colMarca, Veiculo::getMarca);
        Tabelas.coluna(colModelo, Veiculo::getModelo);
        Tabelas.coluna(colCategoria, v -> v.getCategoria().getNome());
        Tabelas.coluna(colPassageiros, v -> String.valueOf(v.getCapacidadePassageiros()));
        Tabelas.coluna(colDiaria, v -> Formatos.moeda(v.getValorDiaria()));
        Tabelas.vazia(tabela, "Informe o período e clique em Consultar.");
        LocalDateTime amanha = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
        inicio.setValor(amanha);
        fim.setValor(amanha.plusDays(1));
    }

    @FXML
    private void consultar() {
        erros.executar(() -> {
            LocalDateTime i = inicio.getValor();
            LocalDateTime f = fim.getValor();
            Campos.periodo(i, f);
            tabela.setItems(Tabelas.itens(disponibilidade.listarDisponiveis(i, f)));
            Tabelas.vazia(tabela, "Nenhum veículo disponível no período.");
            resumo.setText(tabela.getItems().size() + " veículo(s) disponível(is) de "
                    + Formatos.dataHora(i) + " a " + Formatos.dataHora(f) + ".");
        });
    }
}
