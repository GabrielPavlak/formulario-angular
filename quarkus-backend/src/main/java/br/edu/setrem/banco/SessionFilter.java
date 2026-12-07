package br.edu.setrem.banco;

import com.auth0.jwt.interfaces.DecodedJWT;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.core.Cookie;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import java.util.Map;

/**
 * JWT recebido SOMENTE em cookie HttpOnly, sem token no localStorage.
 * Metodos de escrita exigem um CSRF vinculado criptograficamente ao JWT.
 */
@Provider @PreMatching @Priority(Priorities.AUTHENTICATION)
public class SessionFilter implements ContainerRequestFilter {
  @Inject SessionService sessions;

  @Override public void filter(ContainerRequestContext request){
    String path=request.getUriInfo().getPath().replaceFirst("^/+","");
    String method=request.getMethod();
    if(path.endsWith("health")||path.endsWith("auth/login")||method.equals("OPTIONS"))return;
    try{
      Cookie cookie=request.getCookies().get("bank_session");
      DecodedJWT jwt=sessions.verify(cookie==null?null:cookie.getValue());
      if(!method.equals("GET")&&!method.equals("HEAD")){
        String csrf=request.getHeaderString("X-CSRF-Token");
        if(!sessions.matchesCsrf(csrf,jwt.getClaim("csrf").asString()))
          throw new ApiException(403,"Token CSRF ausente ou inválido.");
      }
      request.setProperty("loggedUser",jwt.getSubject());
    }catch(ApiException problem){
      request.abortWith(Response.status(problem.status)
        .header("Cache-Control","no-store")
        .entity(Map.of("error",problem.getMessage())).build());
    }
  }
}
