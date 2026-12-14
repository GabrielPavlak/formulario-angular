package br.edu.setrem.banco.entity;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.List;
@Entity @Table(name="conta")
public class Conta extends PanacheEntity {
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="usuario_id",nullable=false) public Usuario usuario;
 @Column(nullable=false,length=100) public String nome;
 @Column(name="saldo_inicial",nullable=false,precision=12,scale=2) public BigDecimal saldoInicial=BigDecimal.ZERO;
 // Regra de POO: saldo é derivado, jamais coluna desatualizável.
 public BigDecimal saldo(){
   BigDecimal saldo=saldoInicial;
   List<Transacao> historico=Transacao.list("conta",this);
   for(Transacao t:historico)saldo=saldo.add(t.tipo=='E'?t.valor:t.valor.negate());
   return saldo.setScale(2);
 }
}