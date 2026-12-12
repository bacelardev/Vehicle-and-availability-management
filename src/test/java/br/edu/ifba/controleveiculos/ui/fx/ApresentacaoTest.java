package br.edu.ifba.controleveiculos.ui.fx;

import br.edu.ifba.controleveiculos.model.*;
import br.edu.ifba.controleveiculos.service.RegraNegocioException;
import br.edu.ifba.controleveiculos.service.VeiculoIndisponivelException;
import br.edu.ifba.controleveiculos.ui.fx.ClassificadorErros.Mensagem;
import br.edu.ifba.controleveiculos.ui.fx.ClassificadorErros.Tipo;
import javafx.scene.control.Alert.AlertType;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Lógica de apresentação testada sem abrir telas. */
class ApresentacaoTest {

    private static final String NBSP = " ";

    // ---- Formatos ----

    @Test void dataHoraNoPadraoBrasileiro() {
        assertEquals("05/03/2026 09:07", Formatos.dataHora(LocalDateTime.of(2026, 3, 5, 9, 7)));
        assertEquals("—", Formatos.dataHora(null));
        assertEquals("31/12/2026", Formatos.data(LocalDate.of(2026, 12, 31)));
    }

    @Test void moedaEmReais() {
        assertEquals("R$" + NBSP + "1.234,50", Formatos.moeda(1234.5));
        assertEquals("R$" + NBSP + "0,00", Formatos.moeda(0));
    }

    @Test void kmComSeparadorDeMilhar() {
        assertEquals("12.346 km", Formatos.km(12345.6));
        assertEquals("0 km", Formatos.km(0));
    }

    @Test void duracaoPorExtenso() {
        assertEquals("sem atraso", Formatos.duracao(Duration.ZERO));
        assertEquals("sem atraso", Formatos.duracao(null));
        assertEquals("sem atraso", Formatos.duracao(Duration.ofHours(-1)));
        assertEquals("menos de 1 min", Formatos.duracao(Duration.ofSeconds(30)));
        assertEquals("45 min", Formatos.duracao(Duration.ofMinutes(45)));
        assertEquals("2 h e 5 min", Formatos.duracao(Duration.ofMinutes(125)));
        assertEquals("1 dia", Formatos.duracao(Duration.ofDays(1)));
        assertEquals("3 dias, 4 h e 1 min", Formatos.duracao(Duration.ofDays(3).plusHours(4).plusMinutes(1)));
    }

    @Test void cpfComMascaraERotulosDeEnum() {
        assertEquals("529.982.247-25", Formatos.cpf("52998224725"));
        assertEquals("123", Formatos.cpf("123"));
        assertEquals("Disponível", Formatos.rotulo(StatusVeiculo.DISPONIVEL));
        assertEquals("Em manutenção", Formatos.rotulo(StatusVeiculo.MANUTENCAO));
        assertEquals("Em andamento", Formatos.rotulo(StatusManutencao.EM_ANDAMENTO));
        assertEquals("Concluída", Formatos.rotulo(StatusManutencao.CONCLUIDA));
        assertEquals("Média", Formatos.rotulo(PrioridadeManutencao.MEDIA));
        assertEquals("Atendente", Formatos.rotulo(PerfilUsuario.ATENDENTE));
    }

    // ---- Campos ----

    @Test void camposValidamAntesDoServico() {
        assertEquals("abc", Campos.obrigatorio("  abc ", "x"));
        assertThrows(IllegalArgumentException.class, () -> Campos.obrigatorio(" ", "placa"));
        assertEquals(2024, Campos.inteiro("2024", "ano"));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> Campos.inteiro("20a4", "ano"));
        assertTrue(e.getMessage().contains("ano"));
        assertEquals(1234.5, Campos.decimal("1.234,5", "diária"));
        assertEquals(99.9, Campos.decimal("99.9", "diária"));
        assertThrows(IllegalArgumentException.class, () -> Campos.decimal("NaN", "diária"));
        assertThrows(IllegalArgumentException.class, () -> Campos.selecionado(null, "a categoria"));
    }

    @Test void camposDeDataHora() {
        LocalDate dia = LocalDate.of(2026, 5, 1);
        assertEquals(LocalDateTime.of(2026, 5, 1, 14, 0), Campos.dataHora(dia, 14, "início"));
        assertThrows(IllegalArgumentException.class, () -> Campos.dataHora(null, 14, "início"));
        assertThrows(IllegalArgumentException.class, () -> Campos.dataHora(dia, 24, "início"));
        assertThrows(IllegalArgumentException.class, () -> Campos.periodo(dia.atTime(10, 0), dia.atTime(10, 0)));
        assertDoesNotThrow(() -> Campos.periodo(dia.atTime(10, 0), dia.atTime(11, 0)));
    }

    // ---- ClassificadorErros / TratadorErros ----

    @Test void classificaCadaExcecao() {
        assertEquals(new Mensagem(Tipo.AVISO, "Veículo indisponível", "alugado"),
                ClassificadorErros.classificar(new VeiculoIndisponivelException("alugado")));
        assertEquals(new Mensagem(Tipo.AVISO, "Operação não realizada", "regra"),
                ClassificadorErros.classificar(new RegraNegocioException("regra")));
        assertEquals(Tipo.VALIDACAO, ClassificadorErros.classificar(new IllegalArgumentException("x")).tipo());
        assertEquals(Tipo.VALIDACAO, ClassificadorErros.classificar(new NumberFormatException("x")).tipo());
        assertEquals("Operação não permitida", ClassificadorErros.classificar(new IllegalStateException("x")).titulo());
        assertEquals(new Mensagem(Tipo.PERMISSAO, "Sem permissão", "negado"),
                ClassificadorErros.classificar(new SecurityException("negado")));
        Mensagem inesperado = ClassificadorErros.classificar(new NullPointerException("nulo"));
        assertEquals(Tipo.ERRO_INESPERADO, inesperado.tipo());
        assertEquals("Erro inesperado", inesperado.titulo());
        assertEquals("NullPointerException: nulo", inesperado.texto());
        assertEquals("Sem detalhes adicionais.", ClassificadorErros.classificar(new IllegalStateException()).texto());
    }

    @Test void desembrulhaExcecaoDeHandlerFxml() {
        RuntimeException doFxml = new RuntimeException(new InvocationTargetException(new RegraNegocioException("placa")));
        assertEquals(new Mensagem(Tipo.AVISO, "Operação não realizada", "placa"), ClassificadorErros.classificar(doFxml));
        RuntimeException comum = new RuntimeException("falhou", new IllegalStateException("interno"));
        assertEquals(Tipo.ERRO_INESPERADO, ClassificadorErros.classificar(comum).tipo());
    }

    @Test void tiposDeAlerta() {
        assertEquals(AlertType.WARNING, TratadorErros.tipoAlerta(Tipo.AVISO));
        assertEquals(AlertType.ERROR, TratadorErros.tipoAlerta(Tipo.VALIDACAO));
        assertEquals(AlertType.ERROR, TratadorErros.tipoAlerta(Tipo.PERMISSAO));
        assertEquals(AlertType.ERROR, TratadorErros.tipoAlerta(Tipo.ERRO_INESPERADO));
    }

    @Test void tratadorNaoDeixaExcecaoEscapar() {
        List<Mensagem> exibidas = new ArrayList<>();
        TratadorErros tratador = new TratadorErros(exibidas::add);
        assertTrue(tratador.executar(() -> { }));
        assertFalse(tratador.executar(() -> { throw new SecurityException("negado"); }));
        assertFalse(tratador.executar(() -> { throw new RegraNegocioException("regra"); }));
        assertEquals(List.of(Tipo.PERMISSAO, Tipo.AVISO), exibidas.stream().map(Mensagem::tipo).toList());
        TratadorErros quebrado = new TratadorErros(m -> { throw new IllegalStateException("sem tela"); });
        assertDoesNotThrow(() -> quebrado.executar(() -> { throw new IllegalArgumentException("x"); }));
    }

    // ---- Permissões por perfil ----

    private static Usuario usuario(int id, PerfilUsuario perfil) {
        return new Usuario(id, "Nome", "u" + id + "@example.test", "senha-segura", perfil);
    }

    @Test void menuDoAdministrador() {
        Usuario admin = usuario(1, PerfilUsuario.ADMINISTRADOR);
        assertEquals(List.of(Tela.DASHBOARD, Tela.VEICULOS, Tela.MANUTENCAO, Tela.USUARIOS),
                PermissoesUi.telasVisiveis(admin));
        assertTrue(PermissoesUi.podeCadastrarVeiculo(admin));
        assertTrue(PermissoesUi.podeRemoverVeiculo(admin));
        assertTrue(PermissoesUi.podeGerenciarManutencao(admin));
        assertTrue(PermissoesUi.podeVerFilaManutencao(admin));
    }

    @Test void atendenteNaoVeUsuariosNemCadastroDeVeiculo() {
        Usuario atendente = usuario(2, PerfilUsuario.ATENDENTE);
        assertEquals(List.of(Tela.DASHBOARD, Tela.VEICULOS, Tela.DISPONIBILIDADE, Tela.RESERVAS, Tela.ALUGUEIS),
                PermissoesUi.telasVisiveis(atendente));
        assertFalse(PermissoesUi.podeVer(atendente, Tela.USUARIOS));
        assertFalse(PermissoesUi.podeCadastrarVeiculo(atendente));
        assertFalse(PermissoesUi.podeRemoverVeiculo(atendente));
        assertTrue(PermissoesUi.podeRegistrarRetirada(atendente));
        assertTrue(PermissoesUi.podeRegistrarDevolucao(atendente));
    }

    @Test void semUsuarioNaoVeNada() {
        assertTrue(PermissoesUi.telasVisiveis(null).isEmpty());
        assertFalse(PermissoesUi.podeCadastrarVeiculo(null));
    }

    // ---- Botões conforme o status da linha ----

    @Test void botoesDeManutencaoSeguemOStatus() {
        Manutencao m = new Manutencao(1, "ABC1234", "Revisão", TipoManutencao.PREVENTIVA,
                PrioridadeManutencao.BAIXA, 0, null, null);
        assertTrue(RegrasAcoes.podeIniciar(m));
        assertFalse(RegrasAcoes.podeConcluir(m));
        assertTrue(RegrasAcoes.podeCancelar(m));
        m.setStatus(StatusManutencao.EM_ANDAMENTO);
        assertFalse(RegrasAcoes.podeIniciar(m));
        assertTrue(RegrasAcoes.podeConcluir(m));
        m.setStatus(StatusManutencao.CONCLUIDA);
        assertFalse(RegrasAcoes.podeConcluir(m));
        assertFalse(RegrasAcoes.podeCancelar(m));
        assertFalse(RegrasAcoes.podeIniciar(null));
    }

    @Test void botoesDeReservaVeiculoEUsuario() {
        Reserva r = new Reserva(1, "ABC1234", "52998224725", LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2));
        assertTrue(RegrasAcoes.podeCancelar(r));
        r.setStatus(StatusReserva.CANCELADA);
        assertFalse(RegrasAcoes.podeCancelar(r));

        Veiculo v = new Veiculo(1, "ABC1234", "M", "X", 2024, 100, new Categoria(1, "Sedan", ""), 5, 0);
        assertTrue(RegrasAcoes.podeRemover(v));
        v.setStatus(StatusVeiculo.RESERVADO);
        assertFalse(RegrasAcoes.podeRemover(v));

        Usuario admin = usuario(1, PerfilUsuario.ADMINISTRADOR);
        Usuario outro = usuario(2, PerfilUsuario.ATENDENTE);
        assertFalse(RegrasAcoes.podeRemover(admin, admin));
        assertTrue(RegrasAcoes.podeRemover(outro, admin));
        outro.desativar();
        assertFalse(RegrasAcoes.podeRemover(outro, admin));
        assertFalse(RegrasAcoes.podeAlterar(outro));
    }

    // ---- Tentativas de login ----

    @Test void tresTentativasDeLogin() {
        ControleTentativas t = new ControleTentativas(3);
        assertFalse(t.registrarFalha());
        assertTrue(t.mensagemFalha().contains("1/3"));
        assertFalse(t.registrarFalha());
        assertTrue(t.registrarFalha());
        assertTrue(t.esgotadas());
        assertTrue(t.mensagemFalha().contains("máximo"));
        assertThrows(IllegalArgumentException.class, () -> new ControleTentativas(0));
    }

    @Test void sessaoExigeLogin() {
        Sessao s = new Sessao();
        assertFalse(s.ativa());
        assertThrows(IllegalStateException.class, s::usuario);
        s.entrar(usuario(1, PerfilUsuario.ADMINISTRADOR));
        assertTrue(s.ativa());
        s.sair();
        assertFalse(s.ativa());
    }
}
