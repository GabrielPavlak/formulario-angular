package br.edu.setrem.banco.exception;
// Herança: regras de domínio especializam RuntimeException e disparam rollback.
public class RegraNegocioException extends RuntimeException {
 public final int status;
 public RegraNegocioException(int status,String message){super(message);this.status=status;}
 public static RegraNegocioException invalido(String msg){return new RegraNegocioException(422,msg);}
 public static RegraNegocioException naoEncontrado(){return new RegraNegocioException(404,"Registro não encontrado.");}
 public static RegraNegocioException conflito(String msg){return new RegraNegocioException(409,msg);}
}