package br.edu.setrem.banco;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;

@Path("/api")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class BankResource {
  @Inject BankService bank;

  @GET @Path("/overview")
  public Map<String,Object> overview(){return bank.overview();}

  @GET @Path("/accounts")
  public List<Map<String,Object>> accounts(){return bank.accounts();}

  @POST @Path("/accounts")
  public Response createAccount(Inputs.Account input){
    return Response.status(201).entity(bank.createAccount(input)).build();
  }

  @GET @Path("/categories")
  public List<Map<String,Object>> categories(){return bank.categories();}

  @POST @Path("/categories")
  public Response createCategory(Inputs.Category input){
    return Response.status(201).entity(bank.createCategory(input)).build();
  }

  @GET @Path("/transactions")
  public List<Map<String,Object>> transactions(
      @QueryParam("accountId") Long accountId,
      @QueryParam("categoryId") Long categoryId,
      @QueryParam("type") String type,
      @QueryParam("from") String from,
      @QueryParam("to") String to,
      @QueryParam("q") String q){
    return bank.transactions(accountId,categoryId,type,from,to,q);
  }

  @POST @Path("/transactions")
  public Response createTransaction(Inputs.Movement input){
    return Response.status(201).entity(bank.createMovement(input)).build();
  }

  @POST @Path("/transfers")
  public Response transfer(Inputs.Transfer input){
    return Response.status(201).entity(bank.transfer(input)).build();
  }
}
