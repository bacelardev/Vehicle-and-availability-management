package br.edu.ifba.controleveiculos.service;

import br.edu.ifba.controleveiculos.Composicao;
import br.edu.ifba.controleveiculos.model.*;
import br.edu.ifba.controleveiculos.structures.Lista;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** Métodos de consulta adicionados para a interface gráfica (sem alterar regras). */
class ConsultasGuiTest {

    static final String CPF = "52998224725";

    @Test void composicaoLigaServicosECriaCategoriaInicial() {
        Composicao c = new Composicao();
        assertNotNull(c.categorias().buscarPorNome(Composicao.CATEGORIA_INICIAL));
        assertFalse(c.usuarios().possuiUsuarios());
        c.usuarios().cadastrarAdministradorInicial("Admin", "admin@example.test", "senha-segura");
        assertTrue(c.usuarios().possuiUsuarios());
    }

    @Test void listarTodasDevolveCopia() {
        CategoriaService s = new CategoriaService();
        s.cadastrar("Sedan", "");
        Lista<Categoria> copia = s.listarTodas();
        copia.adicionar(new Categoria(99, "Intrusa", ""));
        assertEquals(1, s.listarTodas().tamanho());
    }

    @Test void indicadoresExigemPermissaoESomamStatus() {
        Composicao c = new Composicao();
        Usuario admin = c.usuarios().cadastrarAdministradorInicial("Admin", "admin@example.test", "senha-segura");
        Categoria cat = c.categorias().buscarPorNome(Composicao.CATEGORIA_INICIAL);
        c.veiculos().cadastrar(admin, "ABC1234", "M", "X", 2024, 100, cat, 5, 0);
        c.veiculos().cadastrar(admin, "XYZ9999", "M", "Y", 2024, 100, cat, 5, 0);
        c.reservas().reservar("ABC1234", CPF, LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2));
        Indicadores i = c.dashboard().indicadores(admin);
        assertEquals(new Indicadores(2, 1, 1, 0, 0, 1), i);
        assertThrows(SecurityException.class, () -> c.dashboard().indicadores(null));
        assertTrue(c.dashboard().montar(admin).contains("Reservados: 1"));
    }

    @Test void alugueisEmAndamentoETotalKm() {
        Composicao c = new Composicao();
        Usuario admin = c.usuarios().cadastrarAdministradorInicial("Admin", "admin@example.test", "senha-segura");
        Categoria cat = c.categorias().buscarPorNome(Composicao.CATEGORIA_INICIAL);
        c.veiculos().cadastrar(admin, "ABC1234", "M", "X", 2024, 100, cat, 5, 1000);
        c.veiculos().cadastrar(admin, "XYZ9999", "M", "Y", 2024, 100, cat, 5, 2000);
        AluguelService a = c.alugueis();
        a.registrarRetirada("ABC1234", CPF, LocalDateTime.now().plusDays(1));
        a.registrarRetirada("XYZ9999", CPF, LocalDateTime.now().plusDays(1));
        assertEquals(2, a.listarEmAndamento().size());
        a.registrarDevolucao("ABC1234", 1150);
        assertEquals(1, a.listarEmAndamento().size());
        assertEquals("XYZ9999", a.listarEmAndamento().get(0).getPlaca());
        a.registrarDevolucao("XYZ9999", 2050);
        assertEquals(200, a.totalKmPercorridos());
    }

    @Test void filaPrioridadeListadaNaOrdemDeAtendimento() {
        Composicao c = new Composicao();
        Usuario admin = c.usuarios().cadastrarAdministradorInicial("Admin", "admin@example.test", "senha-segura");
        Categoria cat = c.categorias().buscarPorNome(Composicao.CATEGORIA_INICIAL);
        c.veiculos().cadastrar(admin, "ABC1234", "M", "X", 2024, 100, cat, 5, 0);
        c.veiculos().cadastrar(admin, "XYZ9999", "M", "Y", 2024, 100, cat, 5, 0);
        ManutencaoService m = c.manutencao();
        m.registrarManutencao("ABC1234", "Baixa", TipoManutencao.PREVENTIVA, PrioridadeManutencao.BAIXA, 0, null, null);
        m.registrarManutencao("XYZ9999", "Alta", TipoManutencao.CORRETIVA, PrioridadeManutencao.ALTA, 0, null, null);
        Lista<Manutencao> fila = m.listarFilaPrioridade();
        assertEquals(2, fila.tamanho());
        assertEquals("XYZ9999", fila.obter(0).getPlaca());
        assertEquals(m.proximoDaFila(), fila.obter(0));
        fila.remover(0);
        assertEquals(2, m.listarFilaPrioridade().tamanho());
    }
}
