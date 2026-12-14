package br.edu.setrem.banco.entity;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
@Entity @Table(name="transacao",indexes={
 @Index(name="idx_transacao_conta_data",columnList="conta_id,datatransacao"),
 @Index(name="idx_transacao_categoria",columnList="categoria_id")
})
public class Transacao extends PanacheEntity {
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="usuario_id",nullable=false) public Usuario usuario;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="conta_id",nullable=false) public Conta conta;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="categoria_id") public Categoria categoria;
 @Column(nullable=false,length=500) public String descricao;
 @Column(nullable=false,precision=12,scale=2) public BigDecimal valor;
 @Column(nullable=false,length=1) public char tipo;
 @Column(nullable=false) public LocalDate datatransacao;
 @Column(name="transferencia_id",length=36) public String transferenciaId;
}