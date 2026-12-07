package br.edu.setrem.banco;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.Map;

@Provider
public class ApiExceptionMapper implements ExceptionMapper<ApiException> {
  @Override public Response toResponse(ApiException error){
    return Response.status(error.status).header("Cache-Control","no-store")
      .entity(Map.of("error",error.getMessage())).build();
  }
}
