package br.edu.setrem.banco;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Valida valores em centavos e transferencias reais do ledger de DEMONSTRACAO. */
@QuarkusTest
class CenarioGabrielTest {
  @Inject BankService bank;

  @Test
  void valoresDoCenarioGabrielConferemEmTodosOsSaldos() {
    var contas=bank.accounts();
    Map<String,Map<String,Object>> porNome=new HashMap<>();
    for(var c:contas)porNome.put((String)c.get("name"),c);

    assertTrue(porNome.containsKey("Gabriel - Conta corrente"));
    assertTrue(porNome.containsKey("Gabriel - Reserva"));
    assertTrue(porNome.containsKey("Gabriel - Estudos"));

    long corrente=((Number)porNome.get("Gabriel - Conta corrente").get("balanceCents")).longValue();
    long reserva=((Number)porNome.get("Gabriel - Reserva").get("balanceCents")).longValue();
    long estudos=((Number)porNome.get("Gabriel - Estudos").get("balanceCents")).longValue();

    // R$ 5.765,40 de entradas - R$ 3.494,60 de saídas - R$ 1.100,00 em transferências.
    assertEquals(117080L,corrente);
    // R$ 1.685,60 + R$ 850,00 transferidos - R$ 69,90.
    assertEquals(246570L,reserva);
    // R$ 980,00 + R$ 250,00 transferidos - R$ 189,90.
    assertEquals(104010L,estudos);
    assertEquals(467660L,corrente+reserva+estudos);
  }

  @Test
  void lancamentosETransferenciasSaoConsistentes() {
    var contas=bank.accounts();
    Map<String,Long> ids=new HashMap<>();
    for(var c:contas)ids.put((String)c.get("name"),((Number)c.get("id")).longValue());
    long corrente=ids.get("Gabriel - Conta corrente");
    long reserva=ids.get("Gabriel - Reserva");
    long estudos=ids.get("Gabriel - Estudos");

    var registros=bank.transactions(null,null,null,null,null,null);
    var demo=registros.stream().filter(e->Set.of(corrente,reserva,estudos)
      .contains(((Number)e.get("accountId")).longValue())).toList();
    assertEquals(23,demo.size());

    Map<String,List<Map<String,Object>>> transferencias=new HashMap<>();
    for(var registro:demo){
      Object transferId=registro.get("transferId");
      if(transferId!=null)transferencias.computeIfAbsent((String)transferId,k->new ArrayList<>())
        .add(registro);
    }
    assertEquals(2,transferencias.size());
    for(var movimento:transferencias.values()){
      assertEquals(2,movimento.size(),"Uma transferência deve ter débito e crédito.");
      assertEquals(Set.of("TRANSFERENCIA_SAIDA","TRANSFERENCIA_ENTRADA"),
        Set.of((String)movimento.get(0).get("type"),(String)movimento.get(1).get("type")));
      assertEquals(movimento.get(0).get("amountCents"),movimento.get(1).get("amountCents"));
    }

    var categorias=bank.categories();
    assertTrue(categorias.stream().anyMatch(c->"Salário".equals(c.get("name"))));
    assertTrue(categorias.stream().anyMatch(c->"Alimentação".equals(c.get("name"))));
  }
}
