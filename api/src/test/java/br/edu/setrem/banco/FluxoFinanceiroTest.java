package br.edu.setrem.banco;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;
import java.util.Map;
import java.time.LocalDate;
import java.util.UUID;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class FluxoFinanceiroTest {
 private io.restassured.response.Response post(String url,Object body){
   return given().header("X-Requested-With","XMLHttpRequest")
      .contentType(ContentType.JSON).body(body).post(url);
 }
 private String registrar(String email){
   post("/api/auth/registrar",Map.of("nome","Teste POO","email",email,"senha","TesteSenha2026"))
     .then().statusCode(201);
   var login=post("/api/auth/login",Map.of("email",email,"senha","TesteSenha2026"));
   login.then().statusCode(200).header("Set-Cookie",containsString("HttpOnly"))
     .header("Set-Cookie",containsString("SameSite=Strict"));
   assertNotNull(login.getCookie("be_token"));
   return login.getCookie("be_token");
 }
 private io.restassured.specification.RequestSpecification owner(String cookie){
   return given().cookie("be_token",cookie).header("X-Requested-With","XMLHttpRequest")
     .contentType(ContentType.JSON);
 }
 @Test void autenticacaoCriacaoCrudFiltrosEIsolamento(){
   var email1="poo-"+UUID.randomUUID()+"@teste.local";
   var email2="poo-"+UUID.randomUUID()+"@teste.local";
   given().get("/api/contas").then().statusCode(401);
   post("/api/auth/login",Map.of("email","naoexiste@teste.local","senha","senhaerrada"))
     .then().statusCode(401).body("erro",is("E-mail ou senha incorretos."));
   String cookie=registrar(email1);
   String outro=registrar(email2);
   owner(cookie).get("/api/auth/me").then().statusCode(200).body("email",is(email1));
   owner(cookie).get("/api/categorias").then().statusCode(200).body("size()",greaterThanOrEqualTo(10));
   long categoria=owner(cookie).body(Map.of("nome","Combustível","tipo","S"))
     .post("/api/categorias").then().statusCode(201).extract().jsonPath().getLong("id");
   owner(cookie).body(Map.of("nome","Combustível","tipo","S"))
     .post("/api/categorias").then().statusCode(409);
   long entrada=owner(cookie).get("/api/categorias").jsonPath().getList("findAll { it.tipo == 'E' }.id",Long.class).get(0);
   long origem=owner(cookie).body(Map.of("nome","Conta origem","saldoInicial",500))
     .post("/api/contas").then().statusCode(201).extract().jsonPath().getLong("id");
   long destino=owner(cookie).body(Map.of("nome","Conta destino","saldoInicial",0))
     .post("/api/contas").then().statusCode(201).extract().jsonPath().getLong("id");
   owner(outro).get("/api/contas").then().statusCode(200).body("size()",is(0));
   owner(outro).body(Map.of("nome","Ataque","saldoInicial",1))
     .put("/api/contas/"+origem).then().statusCode(404);
   String hoje=LocalDate.now().toString();
   long t=owner(cookie).body(Map.of("descricao","Mercado do mês","valor",125.50,"tipo","S",
     "datatransacao",hoje,"contaId",origem,"categoriaId",categoria))
     .post("/api/transacoes").then().statusCode(201).extract().jsonPath().getLong("id");
   owner(cookie).queryParam("contaId",origem).queryParam("categoriaId",categoria)
     .get("/api/transacoes").then().statusCode(200).body("size()",is(1));
   owner(cookie).body(Map.of("descricao","Combustível","valor",20.25,"tipo","S",
     "datatransacao",hoje,"contaId",origem,"categoriaId",categoria))
     .put("/api/transacoes/"+t).then().statusCode(200).body("descricao",is("Combustível"));
   owner(outro).get("/api/transacoes").then().statusCode(200).body("size()",is(0));
   owner(outro).delete("/api/transacoes/"+t).then().statusCode(404);
   owner(cookie).delete("/api/categorias/"+categoria).then().statusCode(422);
   owner(cookie).delete("/api/contas/"+origem).then().statusCode(422);
   owner(cookie).body(Map.of("descricao","Valor negativo","valor",-1,"tipo","S",
     "datatransacao",hoje,"contaId",origem,"categoriaId",categoria))
     .post("/api/transacoes").then().statusCode(422);
   String req=UUID.randomUUID().toString();
   Map<String,Object> transf=Map.of("origemId",origem,"destinoId",destino,"valor",100,
     "data",hoje,"descricao","Entre minhas contas","requisicaoId",req);
   owner(cookie).body(transf).post("/api/transferencias").then().statusCode(201)
     .body("repetida",is(false)).body("saldoOrigem",comparesEqualTo(379.75f))
     .body("saldoDestino",comparesEqualTo(100f));
   owner(cookie).body(transf).post("/api/transferencias").then().statusCode(201)
     .body("repetida",is(true));
   // Não permitir reutilizar uma chave de transferência alterando a descrição.
   owner(cookie).body(Map.of("origemId",origem,"destinoId",destino,"valor",100,
     "data",hoje,"descricao","Outro propósito","requisicaoId",req))
     .post("/api/transferencias").then().statusCode(409);
   owner(cookie).body(Map.of("origemId",origem,"destinoId",destino,"valor",99999,
     "data",hoje,"descricao","Sem saldo","requisicaoId",UUID.randomUUID().toString()))
     .post("/api/transferencias").then().statusCode(422);
   owner(cookie).get("/api/painel").then().statusCode(200).body("saldoGeral",comparesEqualTo(479.75f));
   owner(cookie).delete("/api/transacoes/"+t).then().statusCode(204);
   owner(cookie).delete("/api/categorias/"+categoria).then().statusCode(204);
   owner(cookie).post("/api/auth/sair").then().statusCode(200)
     .header("Set-Cookie",containsString("Max-Age=0"));
 }
 @Test void antiCsrfNaoAceitaPostSemHeader(){
   given().contentType(ContentType.JSON).body(Map.of("email","x@y.com","senha","abc12345"))
     .post("/api/auth/login").then().statusCode(403);
 }
}