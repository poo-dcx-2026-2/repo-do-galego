package br.ufpb.dcx.poo.biblioteca;

import br.ufpb.dcx.poo.biblioteca.contrato.*;
import br.ufpb.dcx.poo.biblioteca.contrato.excecoes.DadosInvalidosException;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class RelatoriosTest {
    private Biblioteca b;
    private final LocalDate inicio = LocalDate.of(2026, 1, 1);

    @BeforeEach void preparar() throws Exception {
        b = Fabrica.novaBiblioteca();
        b.acervo().cadastrarItem("A", "zebra", "Autor", "Livro", 2020);
        b.acervo().cadastrarItem("B", "Alfa", "Autor", "livro", 2020);
        b.acervo().cadastrarItem("C", "Nunca emprestado", "Autor", "Revista", 2020);
        b.acervo().adicionarExemplar("A", "T1");
        b.acervo().adicionarExemplar("A", "T2");
        b.acervo().adicionarExemplar("B", "T3");
        b.acervo().adicionarExemplar("C", "T4");
        b.usuarios().cadastrarUsuario("001", "Zelia");
        b.usuarios().cadastrarUsuario("002", "Ana");
    }

    @Test void categoriasAgrupamAtivosEDevolvidos() throws Exception {
        b.emprestimos().emprestar("T1", "001", inicio);
        b.emprestimos().devolver("T1", inicio);
        b.emprestimos().emprestar("T3", "002", inicio);
        assertEquals(Map.of("livro", 2L), b.relatorios().emprestimosPorCategoria());
    }

    @Test void ocupacaoExcluiBaixadosEIncluiReservados() throws Exception {
        b.acervo().baixarExemplar("T4");
        b.emprestimos().emprestar("T1", "001", inicio);
        b.emprestimos().emprestar("T2", "001", inicio);
        b.emprestimos().reservar("A", "002", inicio);
        b.emprestimos().devolver("T2", inicio);
        assertEquals(1.0 / 3, b.relatorios().taxaDeOcupacaoDoAcervo(), 1e-9);
    }

    @Test void rankingDesempataPorTituloEExcluiSemEmprestimo() throws Exception {
        b.emprestimos().emprestar("T1", "001", inicio);
        b.emprestimos().devolver("T1", inicio);
        b.emprestimos().emprestar("T3", "002", inicio);
        assertEquals(List.of("B", "A"), b.relatorios().itensMaisEmprestados(10)
                .stream().map(ItemView::codigo).toList());
        assertEquals(List.of("B"), b.relatorios().itensMaisEmprestados(1)
                .stream().map(ItemView::codigo).toList());
        b.emprestimos().emprestar("T2", "001", inicio);
        assertEquals("A", b.relatorios().itensMaisEmprestados(1).get(0).codigo());
    }

    @ParameterizedTest(name = "Limite inválido n={0}")
    @ValueSource(ints = {-1, 0})
    void rejeitaLimiteInvalido(int n) {
        assertThrows(DadosInvalidosException.class, () -> b.relatorios().itensMaisEmprestados(n));
    }

    @ParameterizedTest(name = "Consulta {0} dias após vencimento")
    @ValueSource(ints = {-1, 0, 1})
    void fronteiraDoAtraso(int dias) throws Exception {
        b.emprestimos().emprestar("T1", "001", inicio);
        var data = inicio.plusDays(EmprestimoService.PRAZO_EM_DIAS + dias);
        assertEquals(dias > 0 ? List.of("001") : List.of(), b.relatorios().usuariosComAtraso(data)
                .stream().map(UsuarioView::matricula).toList());
    }

    @Test void atrasadosSemDuplicidadePorMatricula() throws Exception {
        b.emprestimos().emprestar("T1", "001", inicio);
        b.emprestimos().emprestar("T2", "001", inicio);
        b.emprestimos().emprestar("T3", "002", inicio);
        var data = inicio.plusDays(30);
        assertEquals(List.of("001", "002"), b.relatorios().usuariosComAtraso(data)
                .stream().map(UsuarioView::matricula).toList());
        b.emprestimos().devolver("T3", data);
        assertEquals(List.of("001"), b.relatorios().usuariosComAtraso(data)
                .stream().map(UsuarioView::matricula).toList());
    }

    @Test void vazioEDataNula() throws Exception {
        var r = Fabrica.novaBiblioteca().relatorios();
        assertEquals(Map.of(), r.emprestimosPorCategoria());
        assertEquals(0.0, r.taxaDeOcupacaoDoAcervo());
        assertTrue(r.itensMaisEmprestados(1).isEmpty());
        assertTrue(r.usuariosComAtraso(inicio).isEmpty());
        assertThrows(DadosInvalidosException.class, () -> r.usuariosComAtraso(null));
        for (String t : List.of("T1", "T2", "T3", "T4")) b.acervo().baixarExemplar(t);
        assertEquals(0.0, b.relatorios().taxaDeOcupacaoDoAcervo());
    }
}
