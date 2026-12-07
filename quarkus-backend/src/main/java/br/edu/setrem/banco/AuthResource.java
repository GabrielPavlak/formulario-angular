package br.edu.setrem.banco;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.Cookie;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.MediaType;
import java.util.Map;

@Path("/api/auth")
@Produces(MediaType.APPLICATION_JSON)
public class AuthResource {
  @Inject SessionService sessions;

  @POST @Path("/login") @Consumes(MediaType.APPLICATION_JSON)
  public Response login(Inputs.Login request){
    if(request==null||!sessions.validLogin(request.usuario(),request.senha()))
      throw new ApiException(401,"Usuário ou senha de demonstração incorretos.");
    SessionService.Session session=sessions.newSession();
    return Response.ok(Map.of("user","demo","csrfToken",session.csrf(),
      "mode","simulacao"))
      .header("Set-Cookie",sessions.sessionCookie(session.jwt()))
      .header("Cache-Control","no-store").build();
  }

  @GET @Path("/me")
  public Response me(@CookieParam("bank_session") Cookie cookie){
    var jwt=sessions.verify(cookie==null?null:cookie.getValue());
    return Response.ok(Map.of("user",jwt.getSubject(),
      "csrfToken",jwt.getClaim("csrf").asString(),"mode","simulacao"))
      .header("Cache-Control","no-store").build();
  }

  @POST @Path("/logout")
  public Response logout(){
    return Response.ok(Map.of("ok",true))
      .header("Set-Cookie",sessions.expiredCookie())
      .header("Cache-Control","no-store").build();
  }
}
