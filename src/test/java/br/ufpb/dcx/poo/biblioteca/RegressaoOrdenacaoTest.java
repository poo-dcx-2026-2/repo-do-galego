package br.ufpb.dcx.poo.biblioteca;
import org.junit.jupiter.api.Test;import static org.junit.jupiter.api.Assertions.*;import java.util.List;import br.ufpb.dcx.poo.biblioteca.contrato.UsuarioView;
class RegressaoOrdenacaoTest { @Test void ordenaNomeNaoMatricula() throws Exception {var u=Fabrica.novaBiblioteca().usuarios();u.cadastrarUsuario("001","Zelia");u.cadastrarUsuario("003","ana");u.cadastrarUsuario("002","Bruno");assertEquals(List.of("003","002","001"),u.listarUsuarios().stream().map(UsuarioView::matricula).toList());} }
