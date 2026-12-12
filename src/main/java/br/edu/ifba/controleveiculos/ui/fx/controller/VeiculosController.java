package br.edu.ifba.controleveiculos.ui.fx.controller;

import br.edu.ifba.controleveiculos.model.Categoria;
import br.edu.ifba.controleveiculos.model.Usuario;
import br.edu.ifba.controleveiculos.model.Veiculo;
import br.edu.ifba.controleveiculos.service.CategoriaService;
import br.edu.ifba.controleveiculos.service.VeiculoService;
import br.edu.ifba.controleveiculos.ui.fx.*;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.util.StringConverter;

/** Frota: tabela, cadastro (com categoria), remoção e ordenação. */
public class VeiculosController {

    private final VeiculoService veiculos;
    private final CategoriaService categorias;
    private final Sessao sessao;
    private final TratadorErros erros;

    @FXML private TableView<Veiculo> tabela;
    @FXML private TableColumn<Veiculo, String> colPlaca;
    @FXML private TableColumn<Veiculo, String> colMarca;
    @FXML private TableColumn<Veiculo, String> colModelo;
    @FXML private TableColumn<Veiculo, String> colAno;
    @FXML private TableColumn<Veiculo, String> colCategoria;
    @FXML private TableColumn<Veiculo, String> colKm;
    @FXML private TableColumn<Veiculo, String> colDiaria;
    @FXML private TableColumn<Veiculo, String> colStatus;
    @FXML private ComboBox<CriterioOrdenacao> criterio;
    @FXML private Button botaoRemover;
    @FXML private Node formulario;
    @FXML private TextField placa;
    @FXML private TextField marca;
    @FXML private TextField modelo;
    @FXML private TextField ano;
    @FXML private TextField diaria;
    @FXML private TextField capacidade;
    @FXML private TextField km;
    @FXML private ComboBox<Categoria> categoria;
    @FXML private Label mensagem;

    public VeiculosController(VeiculoService veiculos, CategoriaService categorias, Sessao sessao,
                              TratadorErros erros) {
        this.veiculos = veiculos;
        this.categorias = categorias;
        this.sessao = sessao;
        this.erros = erros;
    }

    @FXML
    private void initialize() {
        Tabelas.coluna(colPlaca, Veiculo::getPlaca);
        Tabelas.coluna(colMarca, Veiculo::getMarca);
        Tabelas.coluna(colModelo, Veiculo::getModelo);
        Tabelas.coluna(colAno, v -> String.valueOf(v.getAno()));
        Tabelas.coluna(colCategoria, v -> v.getCategoria().getNome());
        Tabelas.coluna(colKm, v -> Formatos.km(v.getQuilometragemAtual()));
        Tabelas.coluna(colDiaria, v -> Formatos.moeda(v.getValorDiaria()));
        Tabelas.coluna(colStatus, v -> Formatos.rotulo(v.getStatus()));
        Tabelas.vazia(tabela, "Nenhum veículo cadastrado.");

        criterio.getItems().setAll(CriterioOrdenacao.values());
        criterio.getSelectionModel().selectFirst();
        categoria.setConverter(new StringConverter<>() {
            @Override public String toString(Categoria c) { return c == null ? "" : c.getNome(); }
            @Override public Categoria fromString(String s) { return null; }
        });

        Usuario u = sessao.usuario();
        mostrar(formulario, PermissoesUi.podeCadastrarVeiculo(u));
        mostrar(botaoRemover, PermissoesUi.podeRemoverVeiculo(u));
        botaoRemover.disableProperty().bind(tabela.getSelectionModel().selectedItemProperty()
                .map(v -> !RegrasAcoes.podeRemover(v)).orElse(true));

        recarregarCategorias(null);
        recarregar();
    }

    @FXML
    private void cadastrar() {
        mensagem.setText("");
        erros.executar(() -> {
            String p = Campos.obrigatorio(placa.getText(), "placa");
            String ma = Campos.obrigatorio(marca.getText(), "marca");
            String mo = Campos.obrigatorio(modelo.getText(), "modelo");
            int a = Campos.inteiro(ano.getText(), "ano");
            double d = Campos.decimal(diaria.getText(), "diária");
            int cap = Campos.inteiro(capacidade.getText(), "capacidade");
            double k = Campos.decimal(km.getText(), "quilometragem");
            Categoria c = Campos.selecionado(categoria.getValue(), "a categoria");
            Veiculo v = veiculos.cadastrar(sessao.usuario(), p, ma, mo, a, d, c, cap, k);
            for (TextField campo : new TextField[]{placa, marca, modelo, ano, diaria, capacidade, km}) campo.clear();
            recarregar();
            tabela.getSelectionModel().select(v);
            sucesso("Veículo " + v.getPlaca() + " cadastrado.");
        });
    }

    @FXML
    private void novaCategoria() {
        Dialogos.pedirCategoria().ifPresent(dados -> erros.executar(() -> {
            Categoria nova = categorias.cadastrar(dados[0], dados[1]);
            recarregarCategorias(nova);
            sucesso("Categoria " + nova.getNome() + " criada.");
        }));
    }

    @FXML
    private void remover() {
        Veiculo v = tabela.getSelectionModel().getSelectedItem();
        if (v == null) return;
        if (!Dialogos.confirmar("Remover veículo",
                "Remover o veículo " + v.getPlaca() + " (" + v.getModelo() + ")? Esta ação não pode ser desfeita.")) {
            return;
        }
        erros.executar(() -> {
            veiculos.removerPorPlaca(sessao.usuario(), v.getPlaca());
            recarregar();
            sucesso("Veículo " + v.getPlaca() + " removido.");
        });
    }

    @FXML
    private void ordenar() {
        CriterioOrdenacao c = criterio.getValue();
        if (c == null) return;
        erros.executar(() -> {
            veiculos.ordenar(sessao.usuario(), c.comparador());
            recarregar();
        });
    }

    private void recarregar() {
        tabela.setItems(Tabelas.itens(veiculos.listar()));
    }

    private void recarregarCategorias(Categoria selecionar) {
        categoria.setItems(Tabelas.itens(categorias.listarTodas()));
        if (selecionar != null) categoria.getSelectionModel().select(selecionar);
        else categoria.getSelectionModel().selectFirst();
    }

    private void sucesso(String texto) {
        mensagem.getStyleClass().setAll("label", "mensagem-sucesso");
        mensagem.setText(texto);
    }

    private static void mostrar(Node no, boolean visivel) {
        no.setVisible(visivel);
        no.setManaged(visivel);
    }
}
