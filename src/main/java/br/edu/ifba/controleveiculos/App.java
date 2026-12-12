package br.edu.ifba.controleveiculos;

import br.edu.ifba.controleveiculos.model.Categoria;
import br.edu.ifba.controleveiculos.model.Usuario;
import br.edu.ifba.controleveiculos.service.*;
import br.edu.ifba.controleveiculos.ui.*;

import java.util.Scanner;

/** Ponto de composição e inicialização da aplicação de console. */
public final class App {
    private App() { }

    /** Ponto de entrada do console: único lugar que trata o fim da entrada (C3/A2). */
    public static void main(String[] args) {
        try {
            executar();
        } catch (EntradaEncerradaException e) {
            System.out.println();
            System.out.println("Entrada encerrada. O programa foi finalizado.");
        }
    }

    private static void executar() {
        Scanner scanner = new Scanner(System.in);
        Entrada.configurar(scanner);

        CategoriaService categorias = new CategoriaService();
        Categoria padrao = categorias.cadastrar("Geral", "Categoria inicial");
        VeiculoService veiculos = new VeiculoService();
        ManutencaoService manutencao = new ManutencaoService(veiculos);
        ReservaService reservas = new ReservaService(veiculos, manutencao);
        manutencao.conectarReservas(reservas);
        DisponibilidadeService disponibilidade = new DisponibilidadeService(veiculos, reservas, manutencao);
        AluguelService alugueis = new AluguelService(new AluguelRepository(),
                new br.edu.ifba.controleveiculos.model.HistoricoAluguel(),
                veiculos, reservas, manutencao);
        ServicoUsuario usuarios = new ServicoUsuario(100);

        System.out.println("Sistema de Controle de Veículos e Disponibilidade");
        System.out.println("Dados mantidos somente durante esta execução.");
        System.out.println("Categoria inicial disponível: " + padrao.getNome());
        System.out.println("Configure a conta administradora inicial.");
        boolean criado = false;
        while (!criado) {
            String nome = Entrada.texto("Nome do administrador (Enter vazio para cancelar): ");
            if (nome.isBlank()) {
                System.out.println("Configuração cancelada. Encerrando.");
                return;
            }
            String email = Entrada.texto("E-mail do administrador: ");
            String senha = Entrada.texto("Senha do administrador (mínimo 6 caracteres): ");
            try {
                usuarios.cadastrarAdministradorInicial(nome, email, senha);
                criado = true;
            } catch (IllegalArgumentException | IllegalStateException e) {
                // C5: repete a leitura em vez de encerrar
                System.out.println("Não foi possível criar o administrador: " + e.getMessage());
                System.out.println("Tente novamente.");
            }
        }

        Usuario logado = new MenuLogin(usuarios).entrar();
        if (logado == null) {
            System.out.println("Número máximo de tentativas atingido. Encerrando.");
            return;
        }

        ServicoDashboard dashboard = new ServicoDashboard(new FonteDadosFrotaImpl(veiculos, reservas));
        ConsoleMenu menu = new ConsoleMenu(logado, scanner,
                new TelaDashboard(dashboard), new MenuUsuarios(usuarios),
                new TelaVeiculo(scanner, veiculos, categorias),
                new TelaDisponibilidade(scanner, disponibilidade),
                new TelaReserva(scanner, reservas), new TelaAluguel(scanner, alugueis),
                new TelaManutencao(scanner, manutencao, veiculos));
        menu.exibir();
    }
}
