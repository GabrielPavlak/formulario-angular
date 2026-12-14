package br.edu.setrem.banco.security;
import br.edu.setrem.banco.entity.Usuario;
import br.edu.setrem.banco.exception.RegraNegocioException;
import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.NewCookie;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.jwt.JsonWebToken;
import java.time.Instant;
@ApplicationScoped
public class Sessao {
 @Inject JsonWebToken jwt;
 @ConfigProperty(name="banco.jwt.secret") String segredo;
 @ConfigProperty(name="banco.cookie.secure",defaultValue="false") boolean secure;
 public Usuario usuario(){
   try{
     Long id=Long.valueOf(jwt.getSubject());
     Usuario user=Usuario.findById(id);
     if(user==null)throw RegraNegocioException.naoEncontrado();
     return user;
   }catch(NumberFormatException|NullPointerException ex){
     throw new RegraNegocioException(401,"Sessão inválida.");
   }
 }
 public String token(Usuario user){
   if(segredo==null||segredo.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<32)
     throw new IllegalStateException("JWT_SECRET deve conter ao menos 32 bytes.");
   return Jwt.subject(user.id.toString()).issuer("banco-escola")
     .groups("usuario").claim("exp",Instant.now().plusSeconds(3600).getEpochSecond())
     .signWithSecret(segredo);
 }
 public NewCookie cookie(String valor,int seconds){
   return new NewCookie.Builder("be_token").value(valor).path("/api")
     .maxAge(seconds).httpOnly(true).secure(secure).sameSite(NewCookie.SameSite.STRICT).build();
 }
}