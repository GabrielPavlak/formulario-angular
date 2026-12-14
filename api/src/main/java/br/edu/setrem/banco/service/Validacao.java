package br.edu.setrem.banco.service;
import br.edu.setrem.banco.exception.RegraNegocioException;
import java.math.BigDecimal;
import java.time.LocalDate;
public final class Validacao {
 private Validacao(){}
 public static String nome(String s,int max){
   if(s==null||s.trim().length()<2||s.trim().length()>max)
     throw RegraNegocioException.invalido("Nome deve conter entre 2 e "+max+" caracteres.");
   return s.trim();
 }
 public static String descricao(String s){
   if(s==null||s.trim().length()<3||s.trim().length()>500)
     throw RegraNegocioException.invalido("Descrição deve conter entre 3 e 500 caracteres.");
   return s.trim();
 }
 public static BigDecimal valor(BigDecimal v,boolean permiteZero){
   if(v==null||v.scale()>2||v.precision()>12||v.compareTo(BigDecimal.ZERO)<0
       ||(!permiteZero&&v.compareTo(BigDecimal.ZERO)==0))
     throw RegraNegocioException.invalido("Valor inválido. Use até duas casas decimais.");
   return v.setScale(2);
 }
 public static char tipo(String type){
   if(type==null||type.length()!=1||(!type.equals("E")&&!type.equals("S")))
     throw RegraNegocioException.invalido("Tipo deve ser E (entrada) ou S (saída).");
   return type.charAt(0);
 }
 public static LocalDate data(LocalDate date){
   if(date==null||date.isAfter(LocalDate.now()))
     throw RegraNegocioException.invalido("Data inválida ou futura.");
   return date;
 }
}