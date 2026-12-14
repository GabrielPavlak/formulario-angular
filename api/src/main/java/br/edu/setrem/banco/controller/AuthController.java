package br.edu.setrem.banco.controller;
import br.edu.setrem.banco.dto.Dados;
import br.edu.setrem.banco.entity.Usuario;
import br.edu.setrem.banco.security.Sessao;
import br.edu.setrem.banco.service.AutenticacaoService;
import jakarta.annotation.security.PermitAll;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import io.quarkus.security.Authenticated;
import java.util.Map;
@Path("/api/auth") @Produces(MediaType.APPLICATION_JSON)
public class AuthController {
 @Inject AutenticacaoService auth;
 @Inject Sessao sessao;
 @POST @Path("/registrar") @PermitAll @Consumes(MediaType.APPLICATION_JSON)
 public Response registrar(Dados.Registro in){
   return Response.status(201).entity(auth.registrar(in)).build();
 }
 @POST @Path("/login") @PermitAll @Consumes(MediaType.APPLICATION_JSON)
 public Response login(Dados.Login in){
   Usuario u=auth.autenticar(in);
   return Response.ok(new Dados.UsuarioView(u.id,u.nome,u.email))
     .cookie(sessao.cookie(sessao.token(u),3600))
     .header("Cache-Control","no-store").build();
 }
 @GET @Path("/me") @Authenticated
 public Dados.UsuarioView me(){
   Usuario u=sessao.usuario();
   return new Dados.UsuarioView(u.id,u.nome,u.email);
 }
 @POST @Path("/sair") @Authenticated
 public Response sair(){
   return Response.ok(Map.of("ok",true)).cookie(sessao.cookie("",0))
     .header("Cache-Control","no-store").build();
 }
}