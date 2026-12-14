package br.edu.setrem.banco;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;

/** Regressão: credencial inválida antiga não deve bloquear novo login/cadastro. */
@QuarkusTest
class LoginSessionTest {
  @Test
  void loginDevePermitirSubstituirCookieJwtInvalido() {
    String email="login-regressao-"+UUID.randomUUID()+"@teste.local";
    String invalido="jwt-antigo-invalido";
    var post=given().cookie("be_token",invalido)
      .header("X-Requested-With","XMLHttpRequest")
      .contentType(ContentType.JSON);

    post.body(Map.of("nome","Gabriel Teste","email",email,"senha","SenhaTeste2026"))
      .post("/api/auth/registrar").then().statusCode(201);

    given().cookie("be_token",invalido)
      .header("X-Requested-With","XMLHttpRequest")
      .contentType(ContentType.JSON)
      .body(Map.of("email",email,"senha","SenhaTeste2026"))
      .post("/api/auth/login").then()
      .statusCode(200)
      .body("email",is(email))
      .header("Set-Cookie",containsString("HttpOnly"));

    // A alteração não deve afrouxar a proteção das rotas privadas.
    given().cookie("be_token",invalido)
      .get("/api/contas").then().statusCode(401);
    given().cookie("be_token",invalido)
      .get("/api/auth/me").then().statusCode(401);
  }
}
