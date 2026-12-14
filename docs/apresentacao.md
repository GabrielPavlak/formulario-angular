# Roteiro de apresentação e perguntas — Banco Escola

**Gabriel Pavlak · SETREM · POO · Prof. Tiago Luis Cesa Seibel**

## Roteiro de 8 a 10 minutos

**0:00–0:45 — Problema.** "A ideia surgiu de uma planilha de gastos. Cada linha representa uma movimentação; conta e categoria são cadastros; fórmulas e filtros se tornaram telas e regras."

**0:45–1:20 — Tecnologias.** "Angular e Material exibem a interface; Quarkus/Java processa regras; PostgreSQL salva as quatro entidades principais e o proprietário de cada registro."

**1:20–2:00 — Login.** Faça cadastro de teste e login. F12 → Application → Cookies → `be_token`: marque HttpOnly / SameSite Strict. Explique que nenhuma senha ou token fica no localStorage.

**2:00–3:00 — Contas.** Cadastre Conta A com saldo inicial de R$ 500,00 e Conta B com R$ 0,00. Mostre edição e saldo por conta.

**3:00–3:50 — Categorias.** Cadastre Alimentação como saída. Mostre PUT (renomear). Explique que não é permitido apagar categoria em uso.

**3:50–5:10 — Lançamentos.** Na Conta A registre despesa de R$ 125,50 e receita de R$ 100,00. Demonstre editar um lançamento e atualização do saldo.

**5:10–5:50 — Filtros.** No extrato selecione Conta A + Alimentação, com mês ou busca por texto. Use "Baixar planilha" e abra CSV no Excel.

**5:50–6:50 — Transferência.** Confirme uma transferência fictícia de R$ 50,00 de A para B. Confira débito e crédito, e mostre que o saldo geral permanece o mesmo.

**6:50–7:40 — Segurança.** Tente lançar valor superior ao saldo (422). Mostre no código que o usuário do registro vem do JWT.

**7:40–8:45 — Código POO.** Abra `Conta.saldo()`, `Usuario.definirSenha()`, `FinanceiroService.transferir()`, `AuthController` e `Dados.java`. Explique encapsulamento, herança e @Transactional.

**8:45–9:30 — Testes e GitHub.** Mostre os jobs CI e o comando `npm run check`, o README e a organização api/web/docs.

> Imagens ou capturas exibidas devem ser feitas **do aplicativo realmente executado no notebook**. Prévias geradas anteriormente eram ilustrativas e não servem como evidência de funcionamento.

## 15 perguntas que o professor pode fazer

**1. Por que Angular?** A interface é uma aplicação reativa com formulários, sinais de estado e chamadas à API. Código: `web/src/app/sistema.component.ts`.

**2. Por que Quarkus?** É o runtime Java da API, com integração a Jakarta REST, Hibernate/Panache e transações. Código: `api/pom.xml`.

**3. Qual a função do PostgreSQL?** Persistir usuários, contas, categorias e transações com chaves estrangeiras e integridade.

**4. Onde está o encapsulamento?** O campo `senhaHash` é `private`. Só os métodos `definirSenha()` e `senhaConfere()` acessam a senha na classe `Usuario`.

**5. Onde está a herança?** As entidades `Usuario`, `Conta`, `Categoria` e `Transacao` estendem `PanacheEntity`. A exceção do domínio estende `RuntimeException`.

**6. Por que o saldo não é uma coluna?** `Conta.saldo()` calcula saldo inicial + entradas − saídas; assim o saldo corresponde ao histórico de registros.

**7. Por que usar BigDecimal?** Operações decimais têm precisão controlada, evitando erros de float nas somas de dinheiro.

**8. Qual a diferença entre Controller e Service?** Controller define rotas HTTP; Service centraliza validações, filtros e transações, evitando regras duplicadas na interface.

**9. Para que servem os DTOs?** `Dados.java` define records de entrada/saída. Isso evita expor as entidades e o hash de senha no JSON.

**10. O que garante uma transferência correta?** `FinanceiroService.transferir()` valida as duas contas, verifica saldo e grava saída+entrada com `@Transactional`. Se falhar, a operação inteira é revertida.

**11. Por que transferência não aparece como receita do mês?** É uma realocação interna de recursos. `FinanceiroService.painel()` ignora transações com `transferenciaId` no cálculo de receitas/despesas.

**12. Como funciona o filtro por conta e categoria?** O Angular monta parâmetros de pesquisa; `FinanceiroService.transacoes()` aplica condições parametrizadas, verificando primeiro se conta/categoria pertencem ao usuário autenticado.

**13. Como o sistema impede um usuário de ver outro?** O proprietário vem do `sub` do JWT por `Sessao.usuario()`. Todas as consultas por ID incluem o proprietário. IDs de terceiros retornam 404.

**14. O que é JWT HttpOnly?** JWT assinado é enviado como cookie `be_token`, com HttpOnly e SameSite Strict. O JavaScript não lê o JWT. Requisições de escrita exigem cabeçalho `X-Requested-With`.

**15. Como saber se funciona?** Os testes RestAssured cobrem autenticação, isolamento, CRUD, filtros, saldo e transferência; os testes Angular validam a exportação CSV. `npm run check` executa build e testes localmente, e o GitHub Actions executa a validação automatizada.

## Frases importantes

- "Tudo que aparece no simulador são valores fictícios."
- "A tela nunca é a fonte definitiva do saldo: a API recalcula pelo banco."
- "A autenticação identifica o usuário e restringe os dados de cada conta."
- "Um formulário pode validar antes, mas o servidor valida novamente."
- "Cada transferência conserva o patrimônio total, porque é saída e entrada vinculadas."
