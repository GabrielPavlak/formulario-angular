package br.edu.setrem.banco;

public final class Inputs {
  private Inputs(){}
  public record Login(String usuario,String senha){}
  public record Account(String name){}
  public record Category(String name,String type){}
  public record Movement(Long accountId,Long categoryId,String type,Long amountCents,String occurredOn,String description){}
  public record Transfer(Long fromAccountId,Long toAccountId,Long amountCents,String occurredOn,String description,String requestKey){}
}
