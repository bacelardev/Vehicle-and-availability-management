package br.edu.ifba.controleveiculos.ui.fx.controller;

import br.edu.ifba.controleveiculos.service.Indicadores;
import br.edu.ifba.controleveiculos.service.ServicoDashboard;
import br.edu.ifba.controleveiculos.ui.fx.Formatos;
import br.edu.ifba.controleveiculos.ui.fx.Sessao;
import br.edu.ifba.controleveiculos.ui.fx.TratadorErros;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

import java.time.LocalDateTime;
import java.util.List;

/** Cartões com os indicadores da frota (ServicoDashboard.indicadores). */
public class DashboardController {

    private final ServicoDashboard dashboard;
    private final Sessao sessao;
    private final TratadorErros erros;

    @FXML private Label total;
    @FXML private Label disponiveis;
    @FXML private Label reservados;
    @FXML private Label alugados;
    @FXML private Label emManutencao;
    @FXML private Label reservas;
    @FXML private Label atualizadoEm;

    public DashboardController(ServicoDashboard dashboard, Sessao sessao, TratadorErros erros) {
        this.dashboard = dashboard;
        this.sessao = sessao;
        this.erros = erros;
    }

    @FXML
    private void initialize() {
        atualizar();
    }

    @FXML
    private void atualizar() {
        boolean ok = erros.executar(() -> {
            Indicadores i = dashboard.indicadores(sessao.usuario());
            total.setText(String.valueOf(i.totalVeiculos()));
            disponiveis.setText(String.valueOf(i.disponiveis()));
            reservados.setText(String.valueOf(i.reservados()));
            alugados.setText(String.valueOf(i.alugados()));
            emManutencao.setText(String.valueOf(i.emManutencao()));
            reservas.setText(String.valueOf(i.reservasRealizadas()));
            atualizadoEm.setText("Atualizado em " + Formatos.dataHora(LocalDateTime.now()));
        });
        if (!ok) {
            for (Label l : List.of(total, disponiveis, reservados, alugados, emManutencao, reservas)) l.setText("—");
            atualizadoEm.setText("Indicadores indisponíveis para o seu perfil.");
        }
    }
}
