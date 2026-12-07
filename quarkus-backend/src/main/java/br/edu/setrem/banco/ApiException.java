package br.edu.setrem.banco;

public final class ApiException extends RuntimeException {
  public final int status;
  public ApiException(int status,String message){super(message);this.status=status;}
  public static ApiException bad(String message){return new ApiException(400,message);}
  public static ApiException missing(String message){return new ApiException(404,message);}
  public static ApiException conflict(String message){return new ApiException(409,message);}
  public static ApiException unprocessable(String message){return new ApiException(422,message);}
}
