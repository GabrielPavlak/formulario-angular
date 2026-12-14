package br.edu.setrem.banco.controller;
import br.edu.setrem.banco.dto.Dados;
import br.edu.setrem.banco.service.FinanceiroService;
import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
@Path("/api") @Produces(MediaType.APPLICATION_JSON) @Consumes(MediaType.APPLICATION_JSON)
@Authenticated
public class FinanceiroController {
 @Inject FinanceiroService service;
 @GET @Path("/contas") public List<Dados.ContaView> contas(){return service.contas();}
 @POST @Path("/contas") public Response criarConta(Dados.ContaInput c){
   return Response.status(201).entity(service.criarConta(c)).build();
 }
 @PUT @Path("/contas/{id}") public Dados.ContaView editarConta(@PathParam("id") Long id,Dados.ContaInput c){
   return service.editarConta(id,c);
 }
 @DELETE @Path("/contas/{id}") public Response excluirConta(@PathParam("id") Long id){
   service.excluirConta(id);return Response.noContent().build();
 }
 @GET @Path("/categorias") public List<Dados.CategoriaView> categorias(){return service.categorias();}
 @POST @Path("/categorias") public Response criarCategoria(Dados.CategoriaInput c){
   return Response.status(201).entity(service.criarCategoria(c)).build();
 }
 @PUT @Path("/categorias/{id}") public Dados.CategoriaView editarCategoria(@PathParam("id") Long id,Dados.CategoriaInput c){
   return service.editarCategoria(id,c);
 }
 @DELETE @Path("/categorias/{id}") public Response excluirCategoria(@PathParam("id") Long id){
   service.excluirCategoria(id);return Response.noContent().build();
 }
 @GET @Path("/transacoes") public List<Dados.TransacaoView> transacoes(
    @QueryParam("contaId") Long contaId,@QueryParam("categoriaId") Long categoriaId,
    @QueryParam("tipo") String tipo,@QueryParam("mes") String mes,@QueryParam("busca") String busca){
   return service.transacoes(contaId,categoriaId,tipo,mes,busca);
 }
 @POST @Path("/transacoes") public Response criarTransacao(Dados.TransacaoInput t){
   return Response.status(201).entity(service.criarTransacao(t)).build();
 }
 @PUT @Path("/transacoes/{id}") public Dados.TransacaoView editarTransacao(@PathParam("id") Long id,Dados.TransacaoInput t){
   return service.editarTransacao(id,t);
 }
 @DELETE @Path("/transacoes/{id}") public Response excluirTransacao(@PathParam("id") Long id){
   service.excluirTransacao(id);return Response.noContent().build();
 }
 @POST @Path("/transferencias") public Response transferir(Dados.TransferenciaInput t){
   return Response.status(201).entity(service.transferir(t)).build();
 }
 @GET @Path("/painel") public Dados.Painel painel(@QueryParam("mes") String mes){
   return service.painel(mes);
 }
}