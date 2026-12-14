# API Quarkus — Banco Escola

Java 21 · Quarkus 3.40.2 (LTS) · PostgreSQL 17 · Hibernate ORM + Panache · SmallRye JWT · BCrypt.

As operações ficam em `src/main/java/br/edu/setrem/banco/`:
- `entity/`: Usuario, Conta, Categoria, Transacao, herdando de PanacheEntity.
- `dto/Dados.java`: records de entrada e saída.
- `service/`: validação, regras de negócio e `@Transactional`.
- `controller/`: endpoints REST.
- `security/`: sessão JWT HttpOnly e verificação anti-CSRF.
- `exception/`: mensagens de erro `{"erro":"..."}`.

A senha não é armazenada em texto, mas como hash BCrypt. O ID do usuário vem sempre do JWT assinado, não de parâmetros enviados pelo navegador.

Start: `npm run backend` na raiz com PostgreSQL ligado.
Teste: `npm run test:backend` na raiz.
Cenário Gabriel: ao iniciar dev pela primeira vez, o script imprime senha gerada localmente para `gabriel.demo@bancoescola.local`.

O projeto não movimenta dinheiro real.
