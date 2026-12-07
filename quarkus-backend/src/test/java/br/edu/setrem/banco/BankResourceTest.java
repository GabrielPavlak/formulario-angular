package br.edu.setrem.banco;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class BankResourceTest {
  @Test
  void authenticationAndCompleteFinancialFlow(){
    given().when().get("/api/health").then().statusCode(200).body("status",is("ok"));
    given().when().get("/api/overview").then().statusCode(401);
    given().contentType(ContentType.JSON)
      .body(Map.of("usuario","demo","senha","incorreta"))
      .when().post("/api/auth/login").then().statusCode(401);

    var auth=given().contentType(ContentType.JSON)
      .body(Map.of("usuario","demo","senha","demo123456"))
      .when().post("/api/auth/login").then().statusCode(200)
      .header("Set-Cookie",containsString("HttpOnly"))
      .header("Set-Cookie",containsString("SameSite=Strict"))
      .extract().response();
    String cookie=auth.getCookie("bank_session");
    String csrf=auth.jsonPath().getString("csrfToken");
    org.junit.jupiter.api.Assertions.assertNotNull(cookie);

    given().cookie("bank_session",cookie).get("/api/auth/me").then().statusCode(200)
      .body("user",is("demo"));
    given().cookie("bank_session",cookie).get("/api/overview").then().statusCode(200)
      .body("accounts.size()",greaterThanOrEqualTo(3))
      .body("totalBalanceCents",greaterThan(0));
    given().cookie("bank_session",cookie).contentType(ContentType.JSON)
      .body(Map.of("name","Conta sem CSRF"))
      .post("/api/accounts").then().statusCode(403);

    String suffix=UUID.randomUUID().toString().substring(0,8);
    long source=given().cookie("bank_session",cookie).header("X-CSRF-Token",csrf)
      .contentType(ContentType.JSON).body(Map.of("name","Conta Teste Fonte "+suffix))
      .post("/api/accounts").then().statusCode(201).extract().jsonPath().getLong("id");
    long destination=given().cookie("bank_session",cookie).header("X-CSRF-Token",csrf)
      .contentType(ContentType.JSON).body(Map.of("name","Conta Teste Destino "+suffix))
      .post("/api/accounts").then().statusCode(201).extract().jsonPath().getLong("id");
    long depositCategory=given().cookie("bank_session",cookie).header("X-CSRF-Token",csrf)
      .contentType(ContentType.JSON).body(Map.of("name","Receita de testes "+suffix,"type","ENTRADA"))
      .post("/api/categories").then().statusCode(201).extract().jsonPath().getLong("id");
    String today=LocalDate.now().toString();

    given().cookie("bank_session",cookie).header("X-CSRF-Token",csrf)
      .contentType(ContentType.JSON)
      .body(Map.of("accountId",source,"categoryId",depositCategory,"type","ENTRADA",
        "amountCents",50000,"occurredOn",today,"description","Crédito demonstrativo"))
      .post("/api/transactions").then().statusCode(201).body("balanceCents",is(50000));

    given().cookie("bank_session",cookie).header("X-CSRF-Token",csrf)
      .contentType(ContentType.JSON)
      .body(Map.of("accountId",destination,"categoryId",depositCategory,"type","SAIDA",
        "amountCents",500,"occurredOn",today,"description","Categoria errada"))
      .post("/api/transactions").then().statusCode(400);

    String requestKey="chave-transferencia-"+UUID.randomUUID();
    Map<String,Object> transfer=Map.of("fromAccountId",source,"toAccountId",destination,
      "amountCents",12500,"occurredOn",today,"description","Transferência de teste",
      "requestKey",requestKey);
    given().cookie("bank_session",cookie).header("X-CSRF-Token",csrf)
      .contentType(ContentType.JSON).body(transfer).post("/api/transfers")
      .then().statusCode(201).body("duplicate",is(false))
      .body("fromBalanceCents",is(37500)).body("toBalanceCents",is(12500));
    given().cookie("bank_session",cookie).header("X-CSRF-Token",csrf)
      .contentType(ContentType.JSON).body(transfer).post("/api/transfers")
      .then().statusCode(201).body("duplicate",is(true))
      .body("fromBalanceCents",is(37500));

    given().cookie("bank_session",cookie).queryParam("accountId",source)
      .get("/api/transactions").then().statusCode(200).body("size()",is(2));
    given().cookie("bank_session",cookie).queryParam("categoryId",depositCategory)
      .get("/api/transactions").then().statusCode(200).body("size()",is(1));
    given().cookie("bank_session",cookie).queryParam("accountId",destination)
      .get("/api/transactions").then().statusCode(200).body("size()",is(1));

    given().cookie("bank_session",cookie).header("X-CSRF-Token",csrf)
      .contentType(ContentType.JSON).body(Map.of("fromAccountId",source,"toAccountId",destination,
        "amountCents",9999999,"occurredOn",today,"description","Saldo insuficiente",
        "requestKey","sem-saldo-"+suffix))
      .post("/api/transfers").then().statusCode(422);

    given().cookie("bank_session",cookie).header("X-CSRF-Token",csrf)
      .post("/api/auth/logout").then().statusCode(200)
      .header("Set-Cookie",containsString("Max-Age=0"));
  }
}
