package br.edu.ifba.controleveiculos.ui.fx;

import br.edu.ifba.controleveiculos.model.Permissao;
import br.edu.ifba.controleveiculos.model.Usuario;

import java.util.ArrayList;
import java.util.List;

/**
 * Quais telas e ações cada perfil enxerga. Espelha o {@code ConsoleMenu}:
 * a GUI esconde o que o perfil não pode usar, e os serviços continuam
 * verificando as permissões que já verificavam.
 */
public final class PermissoesUi {

    private PermissoesUi() { }

    public static boolean podeVer(Usuario u, Tela tela) {
        if (u == null || tela == null) return false;
        return switch (tela) {
            case DASHBOARD -> tem(u, Permissao.VER_DASHBOARD);
            case VEICULOS -> tem(u, Permissao.CONSULTAR_VEICULOS) || tem(u, Permissao.CADASTRAR_VEICULO);
            case DISPONIBILIDADE -> tem(u, Permissao.VERIFICAR_DISPONIBILIDADE);
            case RESERVAS -> tem(u, Permissao.REALIZAR_RESERVA);
            case ALUGUEIS -> tem(u, Permissao.REGISTRAR_RETIRADA) || tem(u, Permissao.REGISTRAR_DEVOLUCAO);
            case MANUTENCAO -> tem(u, Permissao.CADASTRAR_MANUTENCAO)
                    || tem(u, Permissao.VER_VEICULOS_PARA_MANUTENCAO);
            case USUARIOS -> tem(u, Permissao.GERENCIAR_USUARIOS);
        };
    }

    /** Telas do menu lateral, na ordem do enum. */
    public static List<Tela> telasVisiveis(Usuario u) {
        List<Tela> telas = new ArrayList<>();
        for (Tela t : Tela.values()) {
            if (podeVer(u, t)) telas.add(t);
        }
        return telas;
    }

    public static boolean podeCadastrarVeiculo(Usuario u) { return tem(u, Permissao.CADASTRAR_VEICULO); }

    public static boolean podeRemoverVeiculo(Usuario u) { return tem(u, Permissao.EDITAR_VEICULO); }

    public static boolean podeRegistrarRetirada(Usuario u) { return tem(u, Permissao.REGISTRAR_RETIRADA); }

    public static boolean podeRegistrarDevolucao(Usuario u) { return tem(u, Permissao.REGISTRAR_DEVOLUCAO); }

    public static boolean podeGerenciarManutencao(Usuario u) { return tem(u, Permissao.CADASTRAR_MANUTENCAO); }

    public static boolean podeVerFilaManutencao(Usuario u) {
        return tem(u, Permissao.VER_VEICULOS_PARA_MANUTENCAO);
    }

    private static boolean tem(Usuario u, Permissao p) {
        return u != null && u.temPermissao(p);
    }
}
