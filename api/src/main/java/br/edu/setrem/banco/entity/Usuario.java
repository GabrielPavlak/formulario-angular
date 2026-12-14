package br.edu.setrem.banco.entity;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.persistence.*;
import java.util.Locale;
@Entity @Table(name="usuario",uniqueConstraints=@UniqueConstraint(columnNames="email"))
public class Usuario extends PanacheEntity {
 @Column(nullable=false,length=100) public String nome;
 @Column(nullable=false,length=180) public String email;
 @Column(name="senha_hash",nullable=false,length=120) private String senhaHash;
 // Encapsulamento: nenhum controlador acessa o hash de senha.
 public void definirSenha(String senha){ senhaHash=BcryptUtil.bcryptHash(senha); }
 public boolean senhaConfere(String senha){return senha!=null && BcryptUtil.matches(senha,senhaHash);}
 public static String normalizarEmail(String email){
   return email==null?"":email.trim().toLowerCase(Locale.ROOT);
 }
}