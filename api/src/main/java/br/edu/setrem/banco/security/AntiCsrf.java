package br.edu.setrem.banco.security;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import java.util.Map;
/** Com SameSite=Strict e sem CORS, cabeçalho não pode vir de formulário cross-site. */
@Provider @Priority(Priorities.AUTHENTICATION)
public class AntiCsrf implements ContainerRequestFilter {
 @Override public void filter(ContainerRequestContext ctx){
   String method=ctx.getMethod();
   if(method.equals("GET")||method.equals("HEAD")||method.equals("OPTIONS"))return;
   if(!"XMLHttpRequest".equals(ctx.getHeaderString("X-Requested-With"))){
     ctx.abortWith(Response.status(403).entity(Map.of("erro","Requisição não autorizada.")).build());
   }
 }
}