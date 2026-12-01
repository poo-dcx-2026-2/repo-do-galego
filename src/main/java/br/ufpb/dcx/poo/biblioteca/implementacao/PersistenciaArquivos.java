package br.ufpb.dcx.poo.biblioteca.implementacao;
import br.ufpb.dcx.poo.biblioteca.contrato.*;
import br.ufpb.dcx.poo.biblioteca.contrato.excecoes.*;
import br.ufpb.dcx.poo.biblioteca.implementacao.BibliotecaImpl.*;
import java.io.*;import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.time.LocalDate;import java.util.*;
final class PersistenciaArquivos {
 private static PersistenciaException erro(String m,Exception c){PersistenciaException e=new PersistenciaException(m+": "+c.getMessage());e.initCause(c);return e;}
 private static boolean booleano(String s)throws IOException{if(!s.equals("true")&&!s.equals("false"))throw new IOException("Booleano inválido");return Boolean.parseBoolean(s);}
 private static long sequencia(String id,String prefixo)throws IOException{if(!id.matches(prefixo+"[1-9][0-9]*"))throw new IOException("ID inválido");return Long.parseLong(id.substring(2));}
    private static Path diretorio(){return Path.of(System.getProperty("biblioteca.dados","dados"));}
    private static String cod(String s){return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));}
    private static String dec(String s){return new String(Base64.getUrlDecoder().decode(s),StandardCharsets.UTF_8);}
    private static String linha(String... campos){return String.join(";",campos);}
    private static List<String[]> ler(Path dir,String nome)throws IOException{
        Path arquivo=dir.resolve(nome);if(!Files.exists(arquivo))return List.of();List<String[]> linhas=new ArrayList<>();try(BufferedReader r=Files.newBufferedReader(arquivo,StandardCharsets.UTF_8)){String s;while((s=r.readLine())!=null)if(!s.isBlank())linhas.add(s.split(";",-1));}return linhas;
    }
    private static void gravar(Path dir,String nome,List<String> linhas)throws IOException{
        try(BufferedWriter w=Files.newBufferedWriter(dir.resolve(nome),StandardCharsets.UTF_8)){for(String l:linhas){w.write(l);w.newLine();}}
    }
    static void salvar(BibliotecaImpl b)throws PersistenciaException{
        try{Path dir=diretorio();Files.createDirectories(dir);
            List<String> l=new ArrayList<>();for(Item i:b.itens.values())l.add(linha(cod(i.codigo),cod(i.titulo),cod(i.autoria),cod(i.categoria),""+i.ano));gravar(dir,"itens.txt",l);
            l.clear();for(Exemplar e:b.exemplares.values())l.add(linha(cod(e.tombo),cod(e.item),e.status.name(),e.reserva==null?"":cod(e.reserva)));gravar(dir,"exemplares.txt",l);
            l.clear();for(Usuario u:b.usuarios.values())l.add(linha(cod(u.matricula),cod(u.nome),""+u.ativo));gravar(dir,"usuarios.txt",l);
            l.clear();for(Emprestimo e:b.emprestimos.values())l.add(linha(cod(e.id),cod(e.tombo),cod(e.matricula),e.inicio.toString(),e.devolucao==null?"":e.devolucao.toString()));gravar(dir,"emprestimos.txt",l);
            l.clear();for(Reserva r:b.reservas.values())l.add(linha(cod(r.id),cod(r.item),cod(r.matricula),r.data.toString(),r.tombo==null?"":cod(r.tombo)));gravar(dir,"reservas.txt",l);
        }catch(Exception e){throw erro("Falha ao salvar",e);}
    }
    static void carregar(BibliotecaImpl b)throws PersistenciaException{
        BibliotecaImpl novo=new BibliotecaImpl();Path dir=diretorio();
        try{
            for(String[] a:ler(dir,"itens.txt")){if(a.length!=5)throw new IOException("Item malformado");novo.cadastrarItem(dec(a[0]),dec(a[1]),dec(a[2]),dec(a[3]),Integer.parseInt(a[4]));}
            for(String[] a:ler(dir,"exemplares.txt")){if(a.length!=4)throw new IOException("Exemplar malformado");novo.adicionarExemplar(dec(a[1]),dec(a[0]));Exemplar e=novo.exemplares.get(dec(a[0]));e.status=StatusExemplar.valueOf(a[2]);e.reserva=a[3].isEmpty()?null:dec(a[3]);}
            for(String[] a:ler(dir,"usuarios.txt")){if(a.length!=3)throw new IOException("Usuário malformado");novo.cadastrarUsuario(dec(a[0]),dec(a[1]));novo.usuarios.get(dec(a[0])).ativo=booleano(a[2]);}
            for(String[] a:ler(dir,"emprestimos.txt")){if(a.length!=5)throw new IOException("Empréstimo malformado");String id=dec(a[0]),tombo=dec(a[1]),matricula=dec(a[2]);novo.exemplar(tombo);novo.usuario(matricula);Emprestimo e=new Emprestimo(id,tombo,matricula,LocalDate.parse(a[3]));if(!a[4].isEmpty())e.devolucao=LocalDate.parse(a[4]);if(e.devolucao!=null&&e.devolucao.isBefore(e.inicio))throw new IOException("Data inválida");if(novo.emprestimos.putIfAbsent(id,e)!=null)throw new IOException("ID duplicado");novo.sequenciaEmprestimo=Math.max(novo.sequenciaEmprestimo,sequencia(id,"E-"));}
            for(String[] a:ler(dir,"reservas.txt")){if(a.length!=5)throw new IOException("Reserva malformada");String id=dec(a[0]),item=dec(a[1]),matricula=dec(a[2]);novo.item(item);novo.usuario(matricula);Reserva r=new Reserva(id,item,matricula,LocalDate.parse(a[3]));if(!a[4].isEmpty()){r.tombo=dec(a[4]);novo.exemplar(r.tombo);}if(novo.reservas.putIfAbsent(id,r)!=null)throw new IOException("ID duplicado");novo.sequenciaReserva=Math.max(novo.sequenciaReserva,sequencia(id,"R-"));}
            for(Exemplar e:novo.exemplares.values()){
 long ativos=novo.emprestimos.values().stream().filter(x->x.ativo()&&x.tombo.equals(e.tombo)).count();
 if(ativos!=(e.status==StatusExemplar.EMPRESTADO?1:0))throw new IOException("Estado de empréstimo inconsistente");
 if((e.reserva!=null)!=(e.status==StatusExemplar.RESERVADO))throw new IOException("Estado de reserva inconsistente");
 if(e.reserva!=null){Reserva r=novo.reservas.get(e.reserva);if(r==null||!e.tombo.equals(r.tombo)||!e.item.equals(r.item))throw new IOException("Reserva inconsistente");}
 }
 Set<String> pares=new HashSet<>();for(Reserva r:novo.reservas.values()){if(!pares.add(r.item+"\u0000"+r.matricula))throw new IOException("Reserva duplicada");if(r.tombo!=null&&!r.id.equals(novo.exemplares.get(r.tombo).reserva))throw new IOException("Vínculo inválido");}
 for(Usuario u:novo.usuarios.values())if(novo.ativos(u.matricula)>EmprestimoService.LIMITE_DE_EMPRESTIMOS||(!u.ativo&&novo.ativos(u.matricula)>0))throw new IOException("Usuário inconsistente");
        }catch(Exception e){throw erro("Falha ao carregar",e);}
        b.itens.clear();b.itens.putAll(novo.itens);b.exemplares.clear();b.exemplares.putAll(novo.exemplares);b.usuarios.clear();b.usuarios.putAll(novo.usuarios);b.emprestimos.clear();b.emprestimos.putAll(novo.emprestimos);b.reservas.clear();b.reservas.putAll(novo.reservas);b.sequenciaEmprestimo=novo.sequenciaEmprestimo;b.sequenciaReserva=novo.sequenciaReserva;
    }
}
