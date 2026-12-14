# Banco Escola — Gestão Financeira Pessoal

**Gabriel Pavlak · Programação Orientada a Objetos · SETREM · Prof. Tiago Luis Cesa Seibel**

Aplicação full-stack de gestão financeira: **Angular 22 + Angular Material** no site, **Java 21 + Quarkus 3.40.2 LTS + Hibernate ORM/Panache** na API e **PostgreSQL 17** no banco. A interface mantém o visual azul-marinho e verde-água do Banco Escola.

> **Ambiente de simulação:** contas, valores e movimentações de demonstração são fictícios. Não envia Pix nem realiza operações com instituições financeiras.

## Da planilha ao sistema

A ideia é transformar uma planilha de gastos pessoais em software. Cada **linha do Excel** equivale a uma transação. As colunas **Conta** e **Categoria** viram cadastros relacionais. Os **filtros** da planilha viram consultas por conta/categoria/mês, e as **somas** passam a alimentar o painel de saldos.

| Requisito da avaliação | Onde está |
|---|---|
| Quarkus + Angular | `api/` e `web/` |
| Contas com saldo inicial: criar, ler, editar, excluir | `FinanceiroService` / `FinanceiroController` |
| Categorias: CRUD | `Categoria`, `FinanceiroService` |
| Transações: CRUD com dia, descrição, valor, tipo, conta e categoria | `Transacao` (`descricao varchar(500)`, `valor numeric(12,2)`, `tipo E/S`) |
| Filtro combinado conta + categoria | GET `/api/transacoes` |
| Transferência entre contas | POST `/api/transferencias` e `@Transactional` |
| Saldo individual + geral | GET `/api/painel`; `Conta.saldo()` |
| Cadastro/login/sair; JWT HttpOnly | `AuthController`, `Sessao`, `auth.guard.ts` |

O projeto inclui também resumo mensal, gráficos de categorias, busca textual, exportação CSV Excel PT-BR e formulário de confirmação antes de transferir.

## 1. Requisitos no computador

**Windows 10/11** com **JDK 21 ou superior**, Node.js 22+, Git e PostgreSQL 17. A forma mais simples de usar PostgreSQL é pelo Docker Desktop.

**Não precisa instalar Maven.** O projeto inclui o Maven Wrapper (`api/mvnw` e `api/mvnw.cmd`), que baixa o Maven 3.9.9 na primeira execução. Os scripts `npm run backend` e `npm run test:backend` verificam primeiro a versão do JDK e executam o wrapper. A primeira instalação precisa de conexão à internet.

Para diagnosticar sua máquina em um único comando PowerShell (na raiz):

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\diagnostico.ps1
```

Se faltar algum programa, instale pelo terminal do Windows, quando disponível:

```powershell
winget install --id EclipseAdoptium.Temurin.21.JDK -e
winget install --id OpenJS.NodeJS.LTS -e
winget install --id Git.Git -e
winget install --id GitHub.cli -e
```

Para PostgreSQL, instale Docker Desktop e execute `docker compose up -d`. Se não usar Docker, configure PostgreSQL local com banco `banco_escola`, usuário `banco_escola` e senha local via variáveis `DATABASE_JDBC_URL`, `DATABASE_USER`, `DATABASE_PASSWORD`. Não coloque credenciais reais no Git.

**Porta PostgreSQL ocupada?** Se já existir um serviço usando a 5432, altere a porta externa antes de criar o contêiner (no mesmo PowerShell em que iniciará a API):

```powershell
$env:POSTGRES_PORT="5433"
docker compose up -d
npm run backend
```

A aplicação usa a porta indicada em `POSTGRES_PORT`, exceto quando `DATABASE_JDBC_URL` já foi configurada explicitamente. A porta interna do PostgreSQL permanece 5432. **A variável deve estar definida no terminal que inicia a API**. Para voltar à padrão, execute `Remove-Item Env:POSTGRES_PORT` e reinicie a API. Nunca use `docker compose down -v` para resolver problemas de portas, pois isso elimina os dados do volume.

## 2. Instalação e execução

**Clonar do zero:**

```powershell
git clone https://github.com/GabrielPavlak/formulario-angular.git
cd formulario-angular
npm install --prefix web
docker compose up -d
```

**Atualizar projeto já existente:**

```powershell
git fetch origin
git switch main
git pull origin main
npm install --prefix web
docker compose up -d
```

Abra dois terminais na raiz:

**Terminal A — backend**

```powershell
npm run backend
```

O script gera um segredo JWT e uma senha demonstrativa **somente em arquivos locais ignorados pelo Git**, inicia Quarkus na porta **8080** e imprime no terminal a senha do usuário fictício `gabriel.demo@bancoescola.local`. Copie essa senha para entrar. Ela não foi colocada no repositório.

**Terminal B — frontend**

```powershell
npm start
```

Abra **http://127.0.0.1:4200**. O Angular envia `/api` via proxy local para **http://127.0.0.1:8080**, sem CORS. Use um navegador moderno.

**Primeiro acesso:** faça login no perfil Gabriel (senha exibida no terminal do Quarkus) ou escolha **Criar minha conta**. Cada novo usuário recebe categorias padrão.

### Problemas comuns

| Sintoma | Como resolver |
|---|---|
| O Java é muito antigo ou `javac` não existe | Instale o **JDK 21+**, reinicie o PowerShell e confirme `java -version` e `javac -version`. Se necessário, corrija `JAVA_HOME`. |
| Maven não encontrado | Não instale Maven manualmente: use `npm run backend`, que executa `api/mvnw.cmd` (Windows). A primeira execução baixa o Maven. |
| `port is already allocated` na 5432 | Defina `$env:POSTGRES_PORT="5433"` antes de `docker compose up -d` e de `npm run backend`. |
| `failed to connect to the Docker API` | Abra o Docker Desktop e confira que o serviço está em execução. |
| `Connection refused` no Quarkus | Verifique se PostgreSQL está ativo e se `POSTGRES_PORT` ou `DATABASE_JDBC_URL` aponta para a porta correta. |
| A senha de demonstração não funciona | Ela fica em `api/.dev-demo-password` (arquivo local ignorado pelo Git), mas **só é válida se corresponder à senha salva no PostgreSQL**. Não apague o banco para redefinir o acesso. |

### Se o login não funcionar

1. Atualize o código com `git pull origin main` e reinstale as dependências do frontend com `npm install --prefix web`.
2. Confirme o backend em `http://127.0.0.1:8080/api/health`. Se não responder, inicie o PostgreSQL e o Quarkus pelo terminal.
3. Para entrar no modo **login**, basta preencher **e-mail e senha**. O campo "Nome completo" é obrigatório somente no **cadastro**.
4. Entre no perfil demonstrativo usando o e-mail `gabriel.demo@bancoescola.local` e a senha mostrada pelo terminal. **Se o banco já tinha o usuário Gabriel e a senha local foi alterada desde a criação**, a senha exibida pode não corresponder ao hash salvo no PostgreSQL. Nesse caso, cadastre outro usuário para testar. **Não apague o banco de dados nem o volume Docker para solucionar o login**, pois isso pode destruir lançamentos.
5. Um cookie JWT vencido não deve impedir um novo login. Recarregue a página após atualizar o backend; o sistema substituirá o cookie ao autenticar novamente.
6. Se o servidor estiver desligado, a tela de login exibirá uma mensagem de conexão em vez de aparentar não fazer nada.

Você também pode acompanhar os erros de rede pelo navegador em **F12 → Rede → /api/auth/login**; não publique tokens ou senhas em capturas de tela.


**Importante:** os registros H2 da versão anterior **não são migrados automaticamente** ao PostgreSQL. O H2 histórico permanece disponível no Git e em seus backups anteriores, mas não é importado para o novo sistema.

## 3. Como rodar os testes

Com PostgreSQL em execução:

```powershell
npm run build
npm run test:web
npm run test:backend
```

Ou use `npm run check` para compilar e testar. O GitHub Actions tem jobs separados de Angular e Quarkus/PostgreSQL.

As dependências Maven e npm são baixadas gratuitamente na primeira execução. A aplicação **não está hospedada na internet**: o link do GitHub contém o código que o professor pode compilar e testar no notebook.

## 4. Estrutura

```text
api/
  pom.xml
  mvnw  mvnw.cmd  .mvn/wrapper/ (Maven Wrapper)
  src/main/java/br/edu/setrem/banco/
    entity/       Usuario, Conta, Categoria, Transacao
    dto/          Records (dados de entrada e saída)
    service/      Regras, saldo e transações atômicas
    controller/   Endpoints REST
    security/     JWT HttpOnly e anti-CSRF
    exception/    Erros do domínio
  src/test/       Testes de integração RestAssured
web/
  angular.json
  package.json
  src/app/
    auth.service.ts  auth.guard.ts  csrf.interceptor.ts
    entrar.component.*
    sistema.component.*
    format.ts
scripts/
  start-api.mjs    test-api.mjs    ambiente.mjs    diagnostico.ps1
docs/
  conferencia.md   apresentacao.md   resumo-1-pagina.md
  email-professor.md
docker-compose.yml
```

## 5. Conceitos de POO

- **Encapsulamento:** `Usuario.definirSenha()` grava hash privado e `senhaConfere()` compara com BCrypt; não enviamos senhas em JSON.
- **Herança:** as quatro entidades herdam de `PanacheEntity`; as exceções próprias herdam de `RuntimeException`.
- **Responsabilidade dos objetos:** `Conta.saldo()` calcula o valor do histórico; controladores só recebem HTTP; serviços aplicam as regras.
- **Records:** DTOs de entrada e saída são tipos claros, sem exposição direta das entidades.
- **Transações:** `@Transactional` garante débito e crédito simultâneos em transferência.

## 6. Segurança e limites

O dono dos dados vem **sempre do `sub` do JWT assinado**, armazenado no cookie **HttpOnly, SameSite=Strict** por 1 hora. As rotas privadas têm `@Authenticated`. Requisições POST/PUT/DELETE exigem cabeçalho `X-Requested-With`; senha usa BCrypt. IDs de outros usuários respondem 404.

Isto é um projeto acadêmico, não uma fintech de produção. Não inclui integração bancária real, MFA, antifraude, governança de segredos em produção ou auditoria regulatória. Evite colocar dados sensíveis reais.

## 7. Preparar a apresentação

- [Conferência passo a passo](docs/conferencia.md)
- [Roteiro e 15 perguntas do professor](docs/apresentacao.md)
- [Resumo de estudo em uma página](docs/resumo-1-pagina.md)
- [E-mail de entrega](docs/email-professor.md)
- [Roteiro dos 15 slides](docs/slides-roteiro.md) — a apresentação PowerPoint editável também está disponível como anexo desta conversa

**Link público:** https://github.com/GabrielPavlak/formulario-angular

Referências técnicas: [Quarkus Panache](https://quarkus.io/guides/hibernate-orm-panache/), [Quarkus JWT](https://quarkus.io/guides/security-jwt/), [Angular](https://angular.dev/), [Angular Material](https://material.angular.dev/), [WCAG 2.2](https://www.w3.org/TR/WCAG22/).
