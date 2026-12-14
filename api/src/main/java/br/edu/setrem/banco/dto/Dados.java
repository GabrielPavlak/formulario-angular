package br.edu.setrem.banco.dto;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
// Records tipados impedem que uma entidade e seu proprietário sejam enviados diretamente no JSON.
public final class Dados {
 private Dados(){}
 public record Registro(String nome,String email,String senha){}
 public record Login(String email,String senha){}
 public record UsuarioView(Long id,String nome,String email){}
 public record ContaInput(String nome,BigDecimal saldoInicial){}
 public record ContaView(Long id,String nome,BigDecimal saldoInicial,BigDecimal saldo){}
 public record CategoriaInput(String nome,String tipo){}
 public record CategoriaView(Long id,String nome,String tipo){}
 public record TransacaoInput(String descricao,BigDecimal valor,String tipo,LocalDate datatransacao,Long contaId,Long categoriaId){}
 public record TransacaoView(Long id,String descricao,BigDecimal valor,String tipo,LocalDate datatransacao,
    Long contaId,String contaNome,Long categoriaId,String categoriaNome,String transferenciaId){}
 public record TransferenciaInput(Long origemId,Long destinoId,BigDecimal valor,LocalDate data,String descricao,String requisicaoId){}
 public record TransferenciaView(String transferenciaId,BigDecimal saldoOrigem,BigDecimal saldoDestino,boolean repetida){}
 public record Painel(BigDecimal saldoGeral,List<ContaView> contas,List<TransacaoView> ultimas,
 BigDecimal entradasMes,BigDecimal saidasMes,BigDecimal resultadoMes,Map<String,BigDecimal> porCategoria,String mes){}
}