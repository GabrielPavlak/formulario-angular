# Banco Escola — RESUMO DE ESTUDO (1 página)

**Gabriel Pavlak · POO · Prof. Tiago Luis Cesa Seibel**

**Fala de abertura (30 segundos):** "Transformei a ideia de uma planilha de gastos em sistema web. Cada linha é uma transação com data, descrição, tipo e valor. Conta e categoria viram cadastros, os filtros viram consultas e as somas geram o saldo. O frontend é Angular; a API é Java com Quarkus e Panache; o banco é PostgreSQL. É um ambiente de simulação, sem dinheiro real."

### Arquitetura

**Navegador → Angular (web/src/app) → API REST Quarkus (api/src/main/java) → PostgreSQL**.

- **Usuario.java:** nome/e-mail; senha privada convertida em hash BCrypt (`definirSenha`, `senhaConfere`).
- **Conta.java:** saldo inicial e `saldo()` calculado pelos lançamentos.
- **Categoria.java:** nome e tipo `E`/`S`.
- **Transacao.java:** `descricao varchar(500)`, `valor numeric(12,2)`, data, conta/categoria, tipo e identificação de transferência.
- **FinanceiroService.java:** CRUD completo, filtros combinados, bloqueio de saldo negativo, `transferir()` com `@Transactional`.
- **AutenticacaoService.java:** cadastro e login, categorias iniciais, verificação de e-mail/senha.
- **AuthController/FinanceiroController:** expõem os endpoints, sem devolver entidades diretamente.
- **Sessao.java/AntiCsrf.java:** JWT no cookie HttpOnly, expiração de 1 hora e proteção nas operações de escrita.
- **Dados.java:** DTOs em `record`; **RegraNegocioException:** erros do domínio e herança de RuntimeException.

### Fórmulas e regras

**Saldo da conta = saldo inicial + entradas − saídas.** Valores armazenados em decimal exato (`BigDecimal`), com até 2 casas. Uma transferência de R$ 100,00 gera **Saída** de R$ 100,00 na origem e **Entrada** de R$ 100,00 no destino, na mesma transação SQL. **Saldo geral não muda**. Movimentos internos não entram no resumo de receitas e despesas do mês.

### POO em três palavras

**Encapsulamento:** senha privada e métodos de acesso. **Herança:** PanacheEntity. **Responsabilidade:** entidades representam dados/regras, services calculam e validam, controllers recebem HTTP.

### Segurança

Senha nunca em texto puro no banco; hash BCrypt. JWT assinado com usuário no `sub`, em cookie **HttpOnly / SameSite=Strict**. O dono da informação vem do token, não do formulário. Toda modificação exige `X-Requested-With`. Usuários diferentes nunca compartilham registros.

### Demonstração (ordem simples)

**Login → Início → Criar 2 contas → Criar categoria → Receita → Despesa → Filtro duplo → Editar lançamento → Transferir R$ 100 → Conferir saldos → Sair → Mostrar testes.**

**Perguntas rápidas:**
1. Por que BigDecimal? Evita imprecisão decimal.
2. Por que duas linhas na transferência? Uma é débito, outra crédito.
3. O que faz @Transactional? Confirma tudo ou desfaz tudo.
4. Por que JWT HttpOnly? Script do site não lê o token.
5. O que é PanacheEntity? Herança para persistir entidades com menos código.
6. Por que PostgreSQL? Relacionamentos, transações ACID e integridade.

**GitHub:** https://github.com/GabrielPavlak/formulario-angular
