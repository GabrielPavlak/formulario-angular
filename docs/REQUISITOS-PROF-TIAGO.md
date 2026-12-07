# Requisitos do Prof. Tiago Seibel — checklist

Conforme orientação de avaliação semestral de Programação Orientada a Objeto enviada pelo professor:

- Objetivo: gestão financeira usando **Quarkus e Angular**.
- No mínimo: lançamento de contas, categorias e transações.
- Filtros de transações por **categoria e conta**.
- Transferências entre contas.
- Tela inicial com saldo por conta e geral.
- Autenticação com JWT usando **cookie HttpOnly** ou recurso superior.
- Repositórios organizados (orientação inicial 16/11/2026 por e-mail).
- Explicar compilação e execução.
- Entrega do código no GitHub até **07/12/2026**.
- Demonstração funcionando no notebook do aluno e explicação de trechos do código.

## Correspondência funcional

| Requisito | Arquivo / endpoint | Tela |
|---|---|---|
| Angular | src/app/app.ts | Aplicação completa |
| Quarkus | quarkus-backend/pom.xml | Backend Java |
| Contas | BankService.createAccount /api/accounts | Contas |
| Categorias | BankService.createCategory /api/categories | Categorias |
| Transações | BankService.createMovement /api/transactions | Lançamentos |
| Filtro por conta/categoria | BankService.transactions | Extrato e filtros |
| Transferência entre contas | BankService.transfer | Transferências |
| Saldo individual e geral | BankService.accounts e overview | Início |
| JWT + HttpOnly | SessionService / SessionFilter | Login |
| Compilação | README, npm scripts, Maven, Actions | Demonstração |

Extras: consistência por @Transactional, saldo em centavos inteiros, validação no backend, token CSRF, interface responsiva.

**Aviso:** Simulador educacional sem dinheiro real. A versão Quarkus utiliza H2; não há migração automática do SQLite anterior.
