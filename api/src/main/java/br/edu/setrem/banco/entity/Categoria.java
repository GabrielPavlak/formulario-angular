package br.edu.setrem.banco.entity;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.*;
@Entity @Table(name="categoria",uniqueConstraints=@UniqueConstraint(columnNames={"usuario_id","nome_normalizado","tipo"}))
public class Categoria extends PanacheEntity {
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="usuario_id",nullable=false) public Usuario usuario;
 @Column(nullable=false,length=100) public String nome;
 @Column(name="nome_normalizado",nullable=false,length=100) public String nomeNormalizado;
 @Column(nullable=false,length=1) public char tipo;
}