package br.edu.setrem.banco.service;
import br.edu.setrem.banco.dto.Dados;
import br.edu.setrem.banco.entity.*;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
@ApplicationScoped
public class DemoSeed {
 @Inject AutenticacaoService auth;
 @ConfigProperty(name="banco.demo.seed",defaultValue="false") boolean enabled;
 @ConfigProperty(name="banco.demo.password",defaultValue="") String demoPassword;
 @Transactional void start(@Observes StartupEvent event){
   if(!enabled||demoPassword.length()<8)return;
   if(Usuario.count("email","gabriel.demo@bancoescola.local")>0)return;
   auth.registrar(new Dados.Registro("Gabriel Pavlak","gabriel.demo@bancoescola.local",demoPassword));
   Usuario u=Usuario.find("email","gabriel.demo@bancoescola.local").firstResult();
   Conta corrente=conta(u,"Gabriel - Conta corrente","0.00");
   Conta reserva=conta(u,"Gabriel - Reserva","1685.60");
   Conta estudos=conta(u,"Gabriel - Estudos","980.00");
   LocalDate hoje=LocalDate.now();
   m(u,corrente,"Salário",'E',"4870.00",28,"Salário mensal - crédito simulado",hoje);
   m(u,corrente,"Moradia",'S',"1350.00",26,"Aluguel residencial",hoje);
   m(u,corrente,"Alimentação",'S',"438.76",22,"Supermercado do bairro",hoje);
   m(u,corrente,"Recebimentos",'E',"720.00",20,"Serviço freelancer - recebimento",hoje);
   m(u,corrente,"Serviços",'S',"119.90",18,"Internet residencial",hoje);
   m(u,corrente,"Serviços",'S',"218.35",16,"Conta de energia elétrica",hoje);
   m(u,corrente,"Transporte",'S',"95.00",14,"Transporte e deslocamentos",hoje);
   m(u,corrente,"Saúde",'S',"78.50",12,"Farmácia - itens pessoais",hoje);
   m(u,corrente,"Educação",'S',"640.00",11,"Mensalidade universitária",hoje);
   m(u,corrente,"Alimentação",'S',"72.80",9,"Restaurante",hoje);
   m(u,corrente,"Recebimentos",'E',"175.40",8,"Reembolso de despesas",hoje);
   m(u,corrente,"Lazer",'S',"39.90",6,"Assinatura de streaming",hoje);
   m(u,corrente,"Alimentação",'S',"186.49",5,"Compras de supermercado",hoje);
   m(u,corrente,"Transporte",'S',"225.00",3,"Abastecimento - posto local",hoje);
   m(u,corrente,"Alimentação",'S',"29.90",1,"Café e lanche",hoje);
   m(u,reserva,"Educação",'S',"69.90",10,"Livro para estudo",hoje);
   m(u,estudos,"Educação",'S',"189.90",2,"Curso de programação",hoje);
   transfer(u,corrente,reserva,"850.00",7,"Reserva mensal",hoje);
   transfer(u,corrente,estudos,"250.00",4,"Transferência para estudos",hoje);
 }
 private Conta conta(Usuario user,String nome,String inicial){
   Conta c=new Conta();c.usuario=user;c.nome=nome;c.saldoInicial=new BigDecimal(inicial);c.persist();return c;
 }
 private void m(Usuario u,Conta conta,String categoria,char tipo,String valor,int dias,
                 String descricao,LocalDate hoje){
   Categoria cat=Categoria.find("usuario = ?1 and nome = ?2 and tipo = ?3",u,categoria,tipo).firstResult();
   Transacao t=new Transacao();t.usuario=u;t.conta=conta;t.categoria=cat;t.tipo=tipo;
   t.valor=new BigDecimal(valor);t.descricao=descricao;t.datatransacao=hoje.minusDays(dias);t.persist();
 }
 private void transfer(Usuario u,Conta origem,Conta destino,String valor,int dias,String descricao,LocalDate hoje){
   String id=UUID.randomUUID().toString();
   for(Conta c:new Conta[]{origem,destino}){
     Transacao t=new Transacao();t.usuario=u;t.conta=c;t.categoria=null;
     t.tipo=c==origem?'S':'E';t.valor=new BigDecimal(valor);
     t.descricao=descricao;t.datatransacao=hoje.minusDays(dias);t.transferenciaId=id;t.persist();
   }
 }
}