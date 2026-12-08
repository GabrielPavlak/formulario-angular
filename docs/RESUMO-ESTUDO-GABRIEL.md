# RESUMO PARA ESTUDO - Banco Escola (Gabriel)
### SETREM | Programação Orientada a Objeto | Projeto semestral

> **Aplicação de demonstração.** Os valores estão em reais (R$), mas são **fictícios**. As contas SIM-XXXXX não são contas bancárias reais. O nome Banco Escola e o layout original foram preservados.

## 1. O que o sistema faz? (resposta para falar ao professor)

"Desenvolvi o Banco Escola, um sistema web de gestão financeira com Angular no frontend, Java com Quarkus no backend e banco de dados H2. Ele cadastra contas e categorias, registra entradas e saídas, permite transferências entre contas de demonstração e calcula saldos individuais e o saldo geral. As movimentações podem ser filtradas por conta, categoria, data e tipo. O acesso usa JWT armazenado em cookie HttpOnly. Todas as operações são fictícias."

## 2. Esquema simples da arquitetura

**Usuário no navegador** → **Angular** (telas, campos, botões e tabela) → **API REST Quarkus** (validação, autenticação e regras de negócio) → **H2 SQL** (salva dados e movimentos) → **Quarkus calcula respostas** → **Angular mostra os resultados**.

- `src/app/app.html`: páginas de início, contas, categorias, lançamentos, extrato e transferência.
- `src/app/app.ts`: estado da interface, cálculo do que mostrar, formulários e requisições HTTP.
- `quarkus-backend/.../BankResource.java`: recebe os pedidos nas rotas da API.
- `quarkus-backend/.../BankService.java`: contém regras de saldo, categorias, lançamentos, filtros e transferências.
- `quarkus-backend/.../Database.java`: cria o banco/tabelas e insere os dados fictícios do cenário Gabriel na primeira execução.
- `quarkus-backend/.../SessionService.java`: cria e valida a assinatura do JWT.
- `quarkus-backend/.../SessionFilter.java`: impede acesso privado sem cookie válido e exige CSRF nas alterações.

**Exemplo:** ao clicar em "Transferir", Angular chama `POST /api/transfers`. O Quarkus consulta o H2, verifica contas e saldo, registra débito e crédito dentro de uma transação de banco de dados e devolve o resultado ao Angular.

## 3. Como os valores funcionam

O sistema armazena **centavos como números inteiros**: R$ 25,50 = `2550`. Isso evita arredondamentos de números decimais durante as operações.

Fórmula: **Saldo = soma das entradas + transferências recebidas - soma das saídas - transferências enviadas**.

**Cenário Gabriel, ao iniciar com banco novo** (datas relativas ao dia da criação do banco):

| Conta | Entradas/saldo inicial | Saídas | Transferências | Saldo |
|---|---:|---:|---:|---:|
| Gabriel - Conta corrente | R$ 5.765,40 | R$ 3.494,60 | R$ 1.100,00 enviados | **R$ 1.170,80** |
| Gabriel - Reserva | R$ 1.685,60 | R$ 69,90 | R$ 850,00 recebidos | **R$ 2.465,70** |
| Gabriel - Estudos | R$ 980,00 | R$ 189,90 | R$ 250,00 recebidos | **R$ 1.040,10** |
| **TOTAL GERAL** | | | Transferências se anulam | **R$ 4.676,60** |

**Prova do cálculo:** R$ 1.170,80 + R$ 2.465,70 + R$ 1.040,10 = **R$ 4.676,60**.

**Transações de exemplo do extrato:** salário de R$ 4.870,00; serviço freelancer de R$ 720,00; supermercado de R$ 438,76; aluguel de R$ 1.350,00; internet de R$ 119,90; mensalidade universitária de R$ 640,00; abastecimento de R$ 225,00; transferências de R$ 850,00 e R$ 250,00.

**Importante:** esses saldos são o resultado do **cenário inicial**. Ao cadastrar novos movimentos, os números mudam. Se o H2 antigo ainda existir no notebook, os novos exemplos não substituem registros anteriores automaticamente.

## 4. As quatro tabelas principais

| Tabela | Guarda | Relacionamentos |
|---|---|---|
| `accounts` | ID, nome da conta, código fictício, status | Uma conta tem vários movimentos |
| `categories` | ID, nome da categoria, tipo ENTRADA ou SAIDA | Uma categoria classifica vários movimentos |
| `movements` | ID, conta, categoria, valor, data, descrição e tipo | Contém os lançamentos que formam o saldo |
| `transfers` | ID, origem, destino, valor, data, descrição e chave única | Vincula os dois movimentos da transferência |

**PK** (chave primária) identifica o registro de uma tabela. **FK** (chave estrangeira) liga o registro a outra tabela. Exemplo: `movements.account_id` referencia `accounts.id`.

## 5. Transferência: o que acontece passo a passo?

Exemplo: transferir **R$ 100,00** da conta corrente para Reserva.

1. Angular coleta origem, destino, valor, data e descrição e mostra a conferência.
2. A API Quarkus valida se a origem é diferente do destino e se existem as duas contas.
3. O backend verifica se há saldo suficiente na origem.
4. Grava um lançamento `TRANSFERENCIA_SAIDA` de 10.000 centavos na origem.
5. Grava `TRANSFERENCIA_ENTRADA` de 10.000 centavos no destino, ambos ligados à mesma transferência.
6. Com `@Transactional`, se houver erro, a operação inteira é desfeita.
7. A chave de requisição impede que a mesma transferência seja duplicada ao reenviar.

Saldos após esta operação de exemplo (em banco novo, sem outras alterações): Corrente **R$ 1.070,80**; Reserva **R$ 2.565,70**; Estudos **R$ 1.040,10**; Total **R$ 4.676,60**. **O total não muda** porque o dinheiro fictício apenas mudou de conta.

## 6. O que é autenticação JWT em cookie HttpOnly?

- O usuário de teste faz login (`demo`) com uma senha local demonstrativa.
- O Quarkus gera um **JWT assinado** com validade de 8 horas e o envia no cookie `bank_session`.
- `HttpOnly` faz com que scripts JavaScript não possam ler esse cookie.
- `SameSite=Strict` restringe envio em contextos de navegação entre sites.
- Em ações de escrita, o navegador envia também um token **CSRF** vinculado à sessão; Quarkus confere antes de alterar o banco.
- Se não houver sessão válida, rotas privadas devem responder **401**; se o CSRF não for válido, uma alteração deve responder **403**.

**Limite importante:** isso é autenticação de **operador demonstrativo único**, não contas individuais com autorização bancária real.

## 7. Onde entra Programação Orientada a Objeto (POO)?

- **Classe:** `BankService` reúne as regras e métodos do domínio financeiro.
- **Objeto:** instâncias criadas/gerenciadas pelo Quarkus por injeção de dependência.
- **Encapsulamento:** cálculo de saldo, validação e inserção de movimento estão dentro do serviço e não são manipulados diretamente pela tela.
- **Responsabilidade única:** `BankResource` lida com HTTP; `BankService` com regras; `Database` com estrutura de dados.
- **Record Java:** `Inputs.Movement` e `Inputs.Transfer` representam dados de entrada com tipos definidos.
- **Exceções:** `ApiException` representa erros do domínio, como conta inexistente e saldo insuficiente.
- **Transações:** `@Transactional` delimita operações que precisam ser consistentes.

Não é necessário afirmar que o projeto utiliza herança ou polimorfismo se esses conceitos não forem relevantes aos trechos apresentados.

## 8. Demonstração ao professor - roteiro de 5 a 7 minutos

**0:00-0:40 | Apresentação:** descreva objetivo, Java/Quarkus + Angular + H2 e diga que é uma simulação.

**0:40-1:30 | Login:** entre com `demo` e senha de desenvolvimento. Explique JWT HttpOnly, sem mostrar segredos.

**1:30-2:20 | Painel e contas:** mostre o nome Gabriel, os saldos por conta e o total geral de R$ 4.676,60 (se o banco estiver recém-criado).

**2:20-3:10 | Categorias e lançamentos:** escolha uma conta, registre uma saída pequena, por exemplo R$ 12,50 na categoria Alimentação. Explique como o saldo diminui.

**3:10-4:00 | Extrato:** aplique filtros por conta e categoria, mostre registros e exporte CSV.

**4:00-5:00 | Transferência:** transfira R$ 100,00 entre Corrente e Reserva. Confira saldos antes/depois e mostre que o saldo geral permanece igual.

**5:00-6:30 | Código:** abra `BankService.java` para mostrar `createMovement`, `transfer` e `accounts`; abra `SessionFilter.java` para mostrar autenticação.

**6:30-7:00 | Validações:** tente lançar despesa superior ao saldo e explique que o backend recusa; mostre testes e instruções de execução.

## 9. Perguntas que o professor pode fazer

**Por que usar Angular?** Para construir os componentes de interface e atualizar saldos e extrato conforme os dados retornados pela API.

**Por que Quarkus?** Para executar a API Java com injeção de dependência, autenticação e regras de negócio no servidor.

**Por que H2?** É um banco relacional persistente em arquivo, suficiente para rodar a demonstração local. Não é um banco de produção bancária.

**Por que o saldo não é editável diretamente?** Porque o saldo é calculado a partir dos lançamentos; isso evita que o valor exibido se desconecte do histórico.

**Por que há dois movimentos em uma transferência?** Um representa a saída da origem e outro a entrada no destino. Ambos pertencem ao mesmo `transfer_id`.

**O que acontece se uma das partes falhar?** A transação não deve ser parcialmente confirmada, evitando débito sem crédito.

**Como filtra por conta e categoria?** Angular envia os parâmetros de pesquisa à API, e `BankService.transactions` monta a consulta SQL parametrizada, retornando apenas os registros correspondentes.

**Posso fazer um Pix real?** Não. São transferências entre contas fictícias internas do projeto.

**Se mudar o código de exemplo, as contas já salvas mudam?** Não. O cenário inicial só é inserido quando o banco H2 está vazio. Para testar novamente, faça backup do banco existente antes de recriá-lo.

## 10. Comandos para apresentação no notebook

Na raiz do projeto:

```powershell
git pull origin main
npm ci
npm run check
```

Em dois terminais separados:

```powershell
# Terminal 1
npm run backend
```

```powershell
# Terminal 2
npm start
```

Acesse `http://localhost:4200`. Desenvolvimento: usuário `demo`, senha `demo123456`.

**Se o notebook exibir os dados antigos:** feche o backend e execute `powershell -ExecutionPolicy Bypass -File .scriptsativar-cenario-gabriel.ps1`. Isso **guarda o H2 anterior em backup** e permite gerar os dados do Gabriel na próxima inicialização.

**Link do código:** https://github.com/GabrielPavlak/formulario-angular
