package br.edu.ifba.controleveiculos;

import br.edu.ifba.controleveiculos.model.HistoricoAluguel;
import br.edu.ifba.controleveiculos.service.*;

/**
 * Monta e liga todos os serviços em memória. Compartilhada pelo console
 * ({@link App}) e pela interface gráfica ({@code ui.fx.AppFX}).
 */
public final class Composicao {

    /** Nome da categoria criada na inicialização. */
    public static final String CATEGORIA_INICIAL = "Geral";

    private final CategoriaService categorias = new CategoriaService();
    private final VeiculoService veiculos = new VeiculoService();
    private final ManutencaoService manutencao = new ManutencaoService(veiculos);
    private final ReservaService reservas = new ReservaService(veiculos, manutencao);
    private final DisponibilidadeService disponibilidade = new DisponibilidadeService(veiculos, reservas, manutencao);
    private final AluguelService alugueis = new AluguelService(new AluguelRepository(), new HistoricoAluguel(),
            veiculos, reservas, manutencao);
    private final ServicoUsuario usuarios = new ServicoUsuario(100);
    private final ServicoDashboard dashboard = new ServicoDashboard(new FonteDadosFrotaImpl(veiculos, reservas));

    public Composicao() {
        manutencao.conectarReservas(reservas);
        categorias.cadastrar(CATEGORIA_INICIAL, "Categoria inicial");
    }

    public CategoriaService categorias() { return categorias; }
    public VeiculoService veiculos() { return veiculos; }
    public ManutencaoService manutencao() { return manutencao; }
    public ReservaService reservas() { return reservas; }
    public DisponibilidadeService disponibilidade() { return disponibilidade; }
    public AluguelService alugueis() { return alugueis; }
    public ServicoUsuario usuarios() { return usuarios; }
    public ServicoDashboard dashboard() { return dashboard; }
}
