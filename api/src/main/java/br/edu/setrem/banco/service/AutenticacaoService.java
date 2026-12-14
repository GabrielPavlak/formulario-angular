package br.edu.setrem.banco.service;
import br.edu.setrem.banco.entity.*;
import br.edu.setrem.banco.dto.Dados;
import br.edu.setrem.banco.exception.RegraNegocioException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.util.*;
@ApplicationScoped
public class AutenticacaoService {
 @Transactional public Dados.UsuarioView registrar(Dados.Registro data){
   if(data==null)throw RegraNegocioException.invalido("Informe o cadastro.");
   String nome=Validacao.nome(data.nome(),100);
   String email=Usuario.normalizarEmail(data.email());
   if(!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")||email.length()>180)
     throw RegraNegocioException.invalido("Informe um e-mail válido.");
   if(data.senha()==null||data.senha().length()<8||data.senha().length()>128
      ||!data.senha().matches("(?s).*\\p{L}.*")||!data.senha().matches("(?s).*\\d.*"))
     throw RegraNegocioException.invalido("A senha precisa ter 8 ou mais caracteres, com letras e números.");
   if(Usuario.count("email",email)>0)throw RegraNegocioException.conflito("E-mail já cadastrado.");
   Usuario usuario=new Usuario();usuario.nome=nome;usuario.email=email;
   usuario.definirSenha(data.senha());usuario.persistAndFlush();
   String[][] defaults={{"Salário","E"},{"Recebimentos","E"},{"Outras entradas","E"},
     {"Alimentação","S"},{"Moradia","S"},{"Transporte","S"},{"Saúde","S"},
     {"Educação","S"},{"Lazer","S"},{"Serviços","S"},{"Outras saídas","S"}};
   for(String[] category:defaults){
     Categoria c=new Categoria();c.usuario=usuario;c.nome=category[0];
     c.nomeNormalizado=category[0].toLowerCase(Locale.ROOT);c.tipo=category[1].charAt(0);c.persist();
   }
   return new Dados.UsuarioView(usuario.id,usuario.nome,usuario.email);
 }
 public Usuario autenticar(Dados.Login data){
   String email=Usuario.normalizarEmail(data==null?null:data.email());
   Usuario usuario=Usuario.find("email",email).firstResult();
   if(usuario==null||!usuario.senhaConfere(data.senha()))
     throw new RegraNegocioException(401,"E-mail ou senha incorretos.");
   return usuario;
 }
}