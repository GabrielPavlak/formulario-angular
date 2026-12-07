package br.edu.setrem.banco;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.Map;

@Path("/api/health")
public class HealthResource {
  @GET @Produces(MediaType.APPLICATION_JSON)
  public Map<String,String> health(){
    return Map.of("status","ok","stack","Quarkus + Angular + H2","mode","simulacao");
  }
}
