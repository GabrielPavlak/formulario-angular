package br.edu.setrem.banco.exception;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.Map;
@Provider
public class ErroHandler implements ExceptionMapper<RegraNegocioException> {
 @Override public Response toResponse(RegraNegocioException error){
   return Response.status(error.status).header("Cache-Control","no-store").entity(Map.of("erro",error.getMessage())).build();
 }
}