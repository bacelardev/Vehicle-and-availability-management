package br.edu.ifba.controleveiculos.ui.fx;

import br.edu.ifba.controleveiculos.Composicao;
import br.edu.ifba.controleveiculos.ui.fx.controller.*;
import javafx.util.Callback;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * ControllerFactory do FXMLLoader: cria cada controller passando só os
 * serviços de que ele precisa (sem estáticos globais).
 */
public final class FabricaControllers implements Callback<Class<?>, Object> {

    private final Map<Class<?>, Supplier<Object>> construtores = new HashMap<>();

    public FabricaControllers(Composicao s, Sessao sessao, TratadorErros erros, Navegacao nav) {
        construtores.put(LoginController.class, () -> new LoginController(s.usuarios(), sessao, nav));
        construtores.put(ConfiguracaoInicialController.class,
                () -> new ConfiguracaoInicialController(s.usuarios(), erros, nav));
        construtores.put(PrincipalController.class, () -> new PrincipalController(sessao, erros, nav));
        construtores.put(DashboardController.class, () -> new DashboardController(s.dashboard(), sessao, erros));
        construtores.put(VeiculosController.class, () -> new VeiculosController(s.veiculos(), s.categorias(), sessao, erros));
        construtores.put(DisponibilidadeController.class, () -> new DisponibilidadeController(s.disponibilidade(), erros));
        construtores.put(ReservasController.class, () -> new ReservasController(s.reservas(), s.veiculos(), erros));
        construtores.put(AlugueisController.class, () -> new AlugueisController(s.alugueis(), s.veiculos(), sessao, erros));
        construtores.put(ManutencaoController.class, () -> new ManutencaoController(s.manutencao(), s.veiculos(), sessao, erros));
        construtores.put(UsuariosController.class, () -> new UsuariosController(s.usuarios(), sessao, erros, nav));
    }

    @Override
    public Object call(Class<?> tipo) {
        Supplier<Object> construtor = construtores.get(tipo);
        if (construtor == null) throw new IllegalArgumentException("Controller não registrado: " + tipo.getName());
        return construtor.get();
    }
}
