# Banco Escola — Projeto Semestral SETREM

**Gestão financeira fictícia em Angular 22 + Quarkus 3.40.2 (Java 21) + banco H2 SQL.**
Prof. Tiago Seibel — Programação Orientada a Objeto. Entrega final: 07/12/2026.

**SIMULAÇÃO, SEM DINHEIRO REAL.** Nenhuma operação, conta ou cartão é bancário de verdade.

## Todos os requisitos da avaliação

| Obrigatório | Onde encontrar |
|---|---|
| Frontend Angular | src/app/app.ts, src/app/app.html, src/app/app.css |
| Backend Quarkus | quarkus-backend/pom.xml e classes Java em src/main/java |
| Cadastro de contas | Menu Contas / POST /api/accounts |
| Cadastro de categorias | Menu Categorias / POST /api/categories |
| Lançamentos de entradas e saídas | Menu Lançamentos / POST /api/transactions |
| Filtro por conta e categoria | Menu Extrato e filtros / GET /api/transactions |
| Transferências entre contas | Menu Transferências / POST /api/transfers |
| Saldo por conta e geral | Menu Início / GET /api/overview |
| JWT em cookie HttpOnly | SessionService.java e SessionFilter.java |
| Compilação e execução | Instruções a seguir e GitHub Actions |

## Experiência visual

A interface concentra o saldo consolidado, os saldos individuais e as principais operações em um painel responsivo. O extrato permite **pesquisa, filtros por conta/categoria/tipo/período e exportação CSV dos resultados exibidos**. O painel de gastos consulta seus próprios dados, sem ser alterado pelos filtros do extrato. Para acessibilidade, foram aprimorados os controles de senha, a navegação por teclado, o indicador de página ativa e os alvos de toque.

O aplicativo mantém uma indicação discreta de **simulação** nas telas e nos comprovantes. Informações de arquitetura e funcionamento técnico ficam concentradas na documentação, em vez de ocupar o espaço dos controles bancários.

## Cenário fictício "Gabriel" para apresentação

O nome **Banco Escola** e o layout permanecem iguais. No painel, o perfil é **Gabriel**. Em uma instalação com banco **H2 novo**, são criadas três contas com transações plausíveis em reais: salário, trabalho freelancer, aluguel, supermercado, mensalidade, serviços e **duas transferências internas vinculadas**.

| Conta | Saldo inicial de demonstração após as operações |
|---|---:|
| Gabriel - Conta corrente | **R$ 1.170,80** |
| Gabriel - Reserva | **R$ 2.465,70** |
| Gabriel - Estudos | **R$ 1.040,10** |
| **Saldo geral** | **R$ 4.676,60** |

Os valores estão em centavos inteiros no banco e são **apenas fictícios**, embora sejam apresentados com números realistas. A soma das transferências entre contas não altera o saldo geral.

**Atenção:** o cenário é inserido **somente na criação do H2 vazio**. Se você já executou o projeto, seus dados existentes não são substituídos automaticamente. Para testar o novo cenário sem perder os antigos: pare o Quarkus, execute no PowerShell da raiz `powershell -ExecutionPolicy Bypass -File .scriptsativar-cenario-gabriel.ps1`, e depois inicie o backend. O script move o arquivo H2 anterior para um backup, se ele existir.

Para estudar a apresentação: **[Resumo completo do Gabriel](docs/RESUMO-ESTUDO-GABRIEL.md)**.

## Como instalar no Windows

Pré-requisitos: **JDK 21**, **Apache Maven 3.9+**, Node.js 22+, npm e Git. A primeira compilação precisa de internet.

**Novo projeto:**

    git clone https://github.com/GabrielPavlak/formulario-angular.git
    cd formulario-angular
    npm ci

**Se o projeto já existe:**

    git fetch origin
    git switch main
    git pull origin main
    npm ci

Abra dois terminais na pasta raiz do projeto.

**Terminal 1 — iniciar o Quarkus (porta 8080):**

    npm run backend

O comando executa Maven dentro da pasta quarkus-backend. Alternativa manual:

    cd quarkus-backend
    mvn quarkus:dev

Confira a API em http://127.0.0.1:8080/api/health

**Terminal 2 — iniciar Angular (porta 4200):**

    npm start

Navegue em **http://localhost:4200**. O proxy Angular envia /api para o Quarkus.

Login de teste (SOMENTE no perfil dev): usuário **demo** e senha **demo123456**. Não use credenciais reais.

## Compilação e testes

Na raiz:

    npm run build
    npm test -- --watch=false
    npm run backend:build

Ou tudo em um único comando:

    npm run check

O pacote Quarkus é compilado usando Maven. CI do GitHub executa build e testes Java e Angular.

## Arquitetura

Angular (componentes, formulários, filtros, visualização) → API REST Quarkus (Java, regras, JWT) → H2 SQL (contas, categorias, movimentos, transferências).

Classes principais:

- **BankResource**: endpoints REST
- **BankService**: regras e transações monetárias
- **Database**: tabelas e dados fictícios de demonstração
- **Inputs**: records Java com objetos de entrada
- **SessionService**: criação e verificação do JWT
- **SessionFilter**: verificação do cookie e cabeçalho CSRF

Valores financeiros são inteiros em centavos. Transferências usam uma transação SQL única, bloqueio de linhas de contas, validação de saldo e identificador único de requisição para prevenir duplicidade.

O JWT assinado é guardado em **cookie HttpOnly + SameSite=Strict**. Não fica em localStorage, sessionStorage ou variável Angular. Para POST, o servidor exige um cabeçalho CSRF que corresponde à sessão.

O perfil de desenvolvimento configura um único usuário de demonstração. Para executar outro perfil, forneça variáveis de ambiente BANCO_JWT_SECRET (ao menos 32 bytes) e BANCO_DEMO_PASSWORD, além de servidor HTTPS para que o cookie Secure funcione. **Não usar em produção financeira**: faltam autenticação por usuário final, segregação de contas, auditoria bancária e proteção antifraude real.

## Dados e migração

A base nova é H2 e fica em quarkus-backend/data/banco-escola.mv.db. O sistema cria três contas e dados de demonstração só na primeira inicialização. O arquivo local do banco não deve ser enviado ao GitHub.

**O banco SQLite da versão anterior com Node.js não é convertido automaticamente.** Guarde uma cópia do SQLite antigo se precisar dos lançamentos anteriores. A nova versão usa Quarkus como backend oficial.

O cartão da tela inicial é decorativo, sem dados bancários ou funções de pagamento reais.

## Apresentação

Consulte:
- docs/REQUISITOS-PROF-TIAGO.md — checklist de avaliação
- docs/ROTEIRO-APRESENTACAO.md — execução, demonstração e explicação de POO

Fonte da orientação: captura fornecida pelo aluno, Prof. Tiago Seibel.

Referências técnicas:
- https://quarkus.io/guides/datasource/
- https://quarkus.io/guides/getting-started-testing/
- https://www.rfc-editor.org/rfc/rfc7519
- https://www.w3.org/TR/WCAG22/
