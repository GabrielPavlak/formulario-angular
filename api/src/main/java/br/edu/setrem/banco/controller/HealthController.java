package br.edu.setrem.banco.controller;
import jakarta.annotation.security.PermitAll;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import java.util.Map;
@Path("/api/health") @PermitAll
public class HealthController {
 @GET public Map<String,String> health(){return Map.of("status","ok","sistema","Banco Escola");}
}