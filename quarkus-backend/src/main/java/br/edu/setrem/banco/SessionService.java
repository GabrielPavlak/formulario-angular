package br.edu.setrem.banco;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

@ApplicationScoped
public class SessionService {
  @ConfigProperty(name="bank.jwt.secret") String jwtSecret;
  @ConfigProperty(name="bank.demo.password") String demoPassword;
  @ConfigProperty(name="bank.cookie.secure",defaultValue="false") boolean secureCookie;
  private Algorithm algorithm;
  private JWTVerifier verifier;

  @PostConstruct void init(){
    if(jwtSecret==null||jwtSecret.getBytes(StandardCharsets.UTF_8).length<32)
      throw new IllegalStateException("BANCO_JWT_SECRET deve ter ao menos 32 bytes");
    algorithm=Algorithm.HMAC256(jwtSecret);
    verifier=JWT.require(algorithm).withIssuer("banco-escola-quarkus").build();
  }
  public boolean validLogin(String user,String password){
    byte[] expected=demoPassword.getBytes(StandardCharsets.UTF_8);
    byte[] actual=(password==null?"":password).getBytes(StandardCharsets.UTF_8);
    return "demo".equals(user)&&MessageDigest.isEqual(expected,actual);
  }
  public record Session(String jwt,String csrf){}
  public Session newSession(){
    String csrf=UUID.randomUUID().toString();
    String token=JWT.create()
      .withIssuer("banco-escola-quarkus").withSubject("demo")
      .withClaim("csrf",csrf)
      .withIssuedAt(Instant.now())
      .withExpiresAt(Instant.now().plusSeconds(8*3600))
      .sign(algorithm);
    return new Session(token,csrf);
  }
  public DecodedJWT verify(String token){
    if(token==null||token.isBlank())throw new ApiException(401,"Entre com sua conta de demonstração.");
    try{
      DecodedJWT verified=verifier.verify(token);
      if(!"demo".equals(verified.getSubject()))throw new ApiException(401,"Sessão inválida.");
      return verified;
    }catch(JWTVerificationException e){
      throw new ApiException(401,"Sessão expirada ou inválida. Entre novamente.");
    }
  }
  public boolean matchesCsrf(String presented,String expected){
    return presented!=null&&expected!=null&&MessageDigest.isEqual(
       presented.getBytes(StandardCharsets.UTF_8),expected.getBytes(StandardCharsets.UTF_8));
  }
  public String sessionCookie(String token){
    return "bank_session="+token+"; Path=/api; Max-Age=28800; HttpOnly; SameSite=Strict"
      +(secureCookie?"; Secure":"");
  }
  public String expiredCookie(){
    return "bank_session=; Path=/api; Max-Age=0; HttpOnly; SameSite=Strict"
      +(secureCookie?"; Secure":"");
  }
}
