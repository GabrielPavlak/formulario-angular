package br.edu.setrem.banco.service;

import br.edu.setrem.banco.dto.Dados;
import br.edu.setrem.banco.entity.*;
import br.edu.setrem.banco.exception.RegraNegocioException;
import br.edu.setrem.banco.security.Sessao;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@ApplicationScoped
public class FinanceiroService {
 @Inject Sessao sessao;
 @Inject EntityManager em;
 private Usuario dono(){return sessao.usuario();}
 private static String normalizado(String nome){return nome.trim().toLowerCase(Locale.ROOT);}

 private Conta conta(Long id,Usuario u){
   if(id==null)throw RegraNegocioException.naoEncontrado();
   Conta c=Conta.find("id = ?1 and usuario.id = ?2",id,u.id).firstResult();
   if(c==null)throw RegraNegocioException.naoEncontrado();
   return c;
 }
 private Categoria categoria(Long id,Usuario u){
   if(id==null)throw RegraNegocioException.naoEncontrado();
   Categoria c=Categoria.find("id = ?1 and usuario.id = ?2",id,u.id).firstResult();
   if(c==null)throw RegraNegocioException.naoEncontrado();
   return c;
 }
 private Transacao transacao(Long id,Usuario u){
   if(id==null)throw RegraNegocioException.naoEncontrado();
   Transacao t=Transacao.find("id = ?1 and usuario.id = ?2",id,u.id).firstResult();
   if(t==null)throw RegraNegocioException.naoEncontrado();
   return t;
 }
 private void lock(Conta c){em.lock(c,LockModeType.PESSIMISTIC_WRITE);}
 private void saldoNaoNegativo(Conta c){
   BigDecimal saldo=c.saldo();
   if(saldo.compareTo(BigDecimal.ZERO)<0)
     throw RegraNegocioException.invalido("Saldo insuficiente na conta "+c.nome+".");
   // Evita despesas retroativas que deixam a conta negativa em algum ponto do histórico.
   List<Transacao> ts=Transacao.find("conta = ?1",Sort.by("datatransacao").and("id"),c).list();
   BigDecimal disponivel=c.saldoInicial;
   for(Transacao t:ts){
     disponivel=disponivel.add(t.tipo=='E'?t.valor:t.valor.negate());
     if(disponivel.signum()<0)
       throw RegraNegocioException.invalido("Movimentação deixaria saldo negativo na data informada.");
   }
 }
 private Dados.ContaView cv(Conta c){return new Dados.ContaView(c.id,c.nome,c.saldoInicial,c.saldo());}
 private Dados.CategoriaView gv(Categoria c){return new Dados.CategoriaView(c.id,c.nome,String.valueOf(c.tipo));}
 private Dados.TransacaoView tv(Transacao t){
   return new Dados.TransacaoView(t.id,t.descricao,t.valor,String.valueOf(t.tipo),
     t.datatransacao,t.conta.id,t.conta.nome,t.categoria==null?null:t.categoria.id,
     t.categoria==null?null:t.categoria.nome,t.transferenciaId);
 }
 private void categoriaUnica(Usuario u,String nome,char tipo,Long ignorarId){
   List<Categoria> all=Categoria.list("usuario.id = ?1 and tipo = ?2 and nomeNormalizado = ?3",
     u.id,tipo,normalizado(nome));
   if(all.stream().anyMatch(c->!Objects.equals(c.id,ignorarId)))
     throw RegraNegocioException.conflito("Esta categoria já existe.");
 }
 public List<Dados.ContaView> contas(){
   Usuario u=dono();
   List<Conta> cs=Conta.list("usuario.id",Sort.by("id"),u.id);
   return cs.stream().map(this::cv).toList();
 }
 @Transactional public Dados.ContaView criarConta(Dados.ContaInput in){
   if(in==null)throw RegraNegocioException.invalido("Informe a conta.");
   Conta c=new Conta();c.usuario=dono();
   c.nome=Validacao.nome(in.nome(),100);
   c.saldoInicial=Validacao.valor(in.saldoInicial(),true);
   c.persistAndFlush();
   return cv(c);
 }
 @Transactional public Dados.ContaView editarConta(Long id,Dados.ContaInput in){
   if(in==null)throw RegraNegocioException.invalido("Informe a conta.");
   Conta c=conta(id,dono());lock(c);
   c.nome=Validacao.nome(in.nome(),100);
   c.saldoInicial=Validacao.valor(in.saldoInicial(),true);
   saldoNaoNegativo(c);return cv(c);
 }
 @Transactional public void excluirConta(Long id){
   Conta c=conta(id,dono());lock(c);
   if(Transacao.count("conta",c)>0)
     throw RegraNegocioException.invalido("Não é possível excluir conta com transações.");
   c.delete();
 }
 public List<Dados.CategoriaView> categorias(){
   Usuario u=dono();
   List<Categoria> c=Categoria.list("usuario.id",Sort.by("nome"),u.id);
   return c.stream().map(this::gv).toList();
 }
 @Transactional public Dados.CategoriaView criarCategoria(Dados.CategoriaInput in){
   if(in==null)throw RegraNegocioException.invalido("Informe a categoria.");
   Usuario u=dono();String nome=Validacao.nome(in.nome(),100);
   char tipo=Validacao.tipo(in.tipo());
   categoriaUnica(u,nome,tipo,null);
   Categoria c=new Categoria();c.usuario=u;c.nome=nome;c.nomeNormalizado=normalizado(nome);c.tipo=tipo;
   c.persistAndFlush();return gv(c);
 }
 @Transactional public Dados.CategoriaView editarCategoria(Long id,Dados.CategoriaInput in){
   if(in==null)throw RegraNegocioException.invalido("Informe a categoria.");
   Usuario u=dono();Categoria c=categoria(id,u);
   String nome=Validacao.nome(in.nome(),100);char tipo=Validacao.tipo(in.tipo());
   categoriaUnica(u,nome,tipo,c.id);
   if(c.tipo!=tipo&&Transacao.count("categoria",c)>0)
     throw RegraNegocioException.invalido("Não é possível mudar o tipo de categoria em uso.");
   c.nome=nome;c.nomeNormalizado=normalizado(nome);c.tipo=tipo;
   return gv(c);
 }
 @Transactional public void excluirCategoria(Long id){
   Categoria c=categoria(id,dono());
   if(Transacao.count("categoria",c)>0)
     throw RegraNegocioException.invalido("Não é possível excluir categoria em uso.");
   c.delete();
 }
 private void aplicar(Transacao t,Dados.TransacaoInput in,Usuario u){
   if(in==null)throw RegraNegocioException.invalido("Informe a transação.");
   char tipo=Validacao.tipo(in.tipo());
   Conta c=conta(in.contaId(),u);Categoria cat=categoria(in.categoriaId(),u);
   if(cat.tipo!=tipo)
     throw RegraNegocioException.invalido("Categoria incompatível com a entrada ou saída.");
   t.usuario=u;t.conta=c;t.categoria=cat;t.tipo=tipo;
   t.valor=Validacao.valor(in.valor(),false);
   t.descricao=Validacao.descricao(in.descricao());
   t.datatransacao=Validacao.data(in.datatransacao());
 }
 @Transactional public Dados.TransacaoView criarTransacao(Dados.TransacaoInput in){
   Usuario u=dono();Transacao t=new Transacao();aplicar(t,in,u);
   lock(t.conta);
   t.persistAndFlush();saldoNaoNegativo(t.conta);
   return tv(t);
 }
 @Transactional public Dados.TransacaoView editarTransacao(Long id,Dados.TransacaoInput in){
   Usuario u=dono();Transacao t=transacao(id,u);
   if(t.transferenciaId!=null)
     throw RegraNegocioException.invalido("Edite a transferência completa, não seus lançamentos.");
   Conta anterior=t.conta;
   Conta nova=conta(in==null?null:in.contaId(),u);
   // Bloqueios na mesma ordem para prevenir deadlocks.
   if(anterior.id< nova.id){lock(anterior);lock(nova);}
   else if(anterior.id>nova.id){lock(nova);lock(anterior);}
   else lock(anterior);
   aplicar(t,in,u);em.flush();saldoNaoNegativo(anterior);
   if(anterior.id.longValue()!=nova.id.longValue())saldoNaoNegativo(nova);
   return tv(t);
 }
 @Transactional public void excluirTransacao(Long id){
   Transacao t=transacao(id,dono());
   if(t.transferenciaId!=null)
     throw RegraNegocioException.invalido("Lançamentos de transferência não podem ser excluídos isoladamente.");
   Conta c=t.conta;lock(c);t.delete();em.flush();saldoNaoNegativo(c);
 }
 public List<Dados.TransacaoView> transacoes(Long contaId,Long categoriaId,String tipo,
                                              String mes,String busca){
   Usuario u=dono();
   if(contaId!=null)conta(contaId,u);
   if(categoriaId!=null)categoria(categoriaId,u);
   if(tipo!=null&&!tipo.isBlank())Validacao.tipo(tipo);
   YearMonth ym=null;
   if(mes!=null&&!mes.isBlank()){
     try{ym=YearMonth.parse(mes);}catch(Exception e){throw RegraNegocioException.invalido("Mês inválido.");}
   }
   if(busca!=null&&busca.length()>100)throw RegraNegocioException.invalido("Busca muito longa.");
   StringBuilder hql=new StringBuilder("usuario.id = ?1");
   Map<String,Object> named=new HashMap<>();
   named.put("usuario",u.id);
   String q="usuario.id = :usuario";
   if(contaId!=null){q+=" and conta.id = :conta";named.put("conta",contaId);}
   if(categoriaId!=null){q+=" and categoria.id = :categoria";named.put("categoria",categoriaId);}
   if(tipo!=null&&!tipo.isBlank()){q+=" and tipo = :tipo";named.put("tipo",tipo.charAt(0));}
   if(ym!=null){q+=" and datatransacao >= :inicio and datatransacao < :fim";
     named.put("inicio",ym.atDay(1));named.put("fim",ym.plusMonths(1).atDay(1));}
   if(busca!=null&&!busca.isBlank()){q+=" and lower(descricao) like :busca";
     named.put("busca","%"+busca.trim().toLowerCase(Locale.ROOT)+"%");}
   List<Transacao> rows=Transacao.find(q,Sort.by("datatransacao").descending().and("id",Sort.Direction.Descending),named).page(0,499).list();
   return rows.stream().map(this::tv).toList();
 }
 @Transactional public Dados.TransferenciaView transferir(Dados.TransferenciaInput input){
   if(input==null||input.origemId()==null||input.destinoId()==null)
     throw RegraNegocioException.invalido("Selecione origem e destino.");
   if(input.origemId().equals(input.destinoId()))
     throw RegraNegocioException.invalido("As contas devem ser diferentes.");
   Usuario u=dono();Conta a=conta(input.origemId(),u),b=conta(input.destinoId(),u);
   String req=input.requisicaoId();
   if(req==null||req.isBlank())throw RegraNegocioException.invalido("Identificador da transferência ausente.");
   try{req=UUID.fromString(req).toString();}
   catch(Exception err){throw RegraNegocioException.invalido("Identificador de transferência inválido.");}
   BigDecimal valor=Validacao.valor(input.valor(),false);
   LocalDate data=Validacao.data(input.data());
   String descricao=Validacao.descricao(input.descricao());
   if(a.id<b.id){lock(a);lock(b);}else{lock(b);lock(a);}
   List<Transacao> anteriores=Transacao.list("usuario.id = ?1 and transferenciaId = ?2",u.id,req);
   if(!anteriores.isEmpty()){
     if(anteriores.size()!=2
        ||anteriores.stream().anyMatch(t->!t.datatransacao.equals(data)||!t.descricao.equals(descricao))
        ||anteriores.stream().noneMatch(t->t.conta.id.equals(a.id)&&t.tipo=='S'&&t.valor.compareTo(valor)==0)
        ||anteriores.stream().noneMatch(t->t.conta.id.equals(b.id)&&t.tipo=='E'&&t.valor.compareTo(valor)==0))
       throw RegraNegocioException.conflito("Identificador já usado para outra transferência.");
     return new Dados.TransferenciaView(req,a.saldo(),b.saldo(),true);
   }
   if(a.saldo().compareTo(valor)<0)
      throw RegraNegocioException.invalido("Saldo insuficiente para a transferência.");
   for(Conta c:List.of(a,b)){
     Transacao t=new Transacao();
     t.usuario=u;t.conta=c;t.categoria=null;t.tipo=c.id.equals(a.id)?'S':'E';
     t.valor=valor;t.datatransacao=data;t.descricao=descricao;t.transferenciaId=req;
     t.persist();
   }
   em.flush();
   saldoNaoNegativo(a);saldoNaoNegativo(b);
   return new Dados.TransferenciaView(req,a.saldo(),b.saldo(),false);
 }
 public Dados.Painel painel(String mes){
   Usuario u=dono();YearMonth ym;
   try{ym=mes==null||mes.isBlank()?YearMonth.now():YearMonth.parse(mes);}
   catch(Exception e){throw RegraNegocioException.invalido("Mês inválido.");}
   List<Dados.ContaView> contas=contas();
   BigDecimal total=contas.stream().map(Dados.ContaView::saldo).reduce(BigDecimal.ZERO,BigDecimal::add);
   List<Transacao> todas=Transacao.list("usuario.id",Sort.by("datatransacao").descending().and("id",Sort.Direction.Descending),u.id);
   List<Dados.TransacaoView> recentes=todas.stream().limit(8).map(this::tv).toList();
   List<Transacao> mesDados=todas.stream().filter(t->t.transferenciaId==null
       &&YearMonth.from(t.datatransacao).equals(ym)).toList();
   BigDecimal entradas=mesDados.stream().filter(t->t.tipo=='E').map(t->t.valor)
       .reduce(BigDecimal.ZERO,BigDecimal::add);
   BigDecimal saidas=mesDados.stream().filter(t->t.tipo=='S').map(t->t.valor)
       .reduce(BigDecimal.ZERO,BigDecimal::add);
   Map<String,BigDecimal> porCategoria=new TreeMap<>();
   for(Transacao t:mesDados)if(t.tipo=='S'&&t.categoria!=null)
     porCategoria.merge(t.categoria.nome,t.valor,BigDecimal::add);
   return new Dados.Painel(total,contas,recentes,entradas,saidas,
     entradas.subtract(saidas),porCategoria,ym.toString());
 }
}