# Roteiro de apresentação do Banco Escola — SETREM

## Antes da apresentação
Verifique JDK 21 e Maven 3.9+, Node.js 22+. Rode:
1. Terminal 1: npm run backend
2. Terminal 2: npm start
3. Abra http://localhost:4200
4. Entre com usuário demo e senha demo123456 (somente no modo dev).

## Apresentação prática

1. **Login:** explicar que o Quarkus assina JWT, envia por cookie HttpOnly e verifica a sessão no filtro. O Angular não recebe o token.
2. **Início:** mostrar saldo consolidado e o saldo de cada conta, calculados no SQL.
3. **Contas:** mostrar **Gabriel - Conta corrente (R$ 1.170,80)**, **Gabriel - Reserva (R$ 2.465,70)** e **Gabriel - Estudos (R$ 1.040,10)**. Em banco recém-criado, o total é **R$ 4.676,60**. Depois criar uma conta adicional e mostrar código SIM-XXXXX e saldo zero.
4. **Categorias:** criar categoria fictícia de saída chamada Combustível.
5. **Lançamento:** criar entrada de R$ 200,00 na nova conta (categoria de receita), depois saída de R$ 45,50 (categoria de despesa).
6. **Extrato:** filtrar pela conta e categoria; também demonstrar filtro por data e tipo.
7. **Transferência:** transferir R$ 100,00 fictícios da conta corrente do Gabriel para a reserva. Mostrar a conferência, o saldo de origem reduzido, o destino aumentado e o **saldo geral inalterado**. O código de teste inclui também duas transferências internas no cenário inicial.
8. **Validação:** tentar retirar mais que o saldo. Quarkus deverá recusar sem alterar dados.
9. **Código:** apontar BankService.transfer, createMovement, validateHistory, @Transactional; SessionService e SessionFilter.
10. **Testes:** mostrar npm run check e pipeline GitHub Actions.

## Perguntas sobre Programação Orientada a Objeto

- BankResource coordena chamadas HTTP, sem SQL.
- BankService encapsula as regras de negócio e o acesso ao JDBC.
- Database cria o esquema e dados demonstrativos.
- Inputs define os objetos de entrada como records Java tipados.
- ApiException centraliza erros do domínio.
- @Transactional garante que transferência gere débito e crédito juntos.
- O backend valida tudo mesmo se alguém manipular o frontend.

## Link da entrega
https://github.com/GabrielPavlak/formulario-angular

O GitHub contém **o código**, não um app publicado. A avaliação solicita apresentação do aplicativo rodando no notebook.

## Resumo para estudar

Consulte [RESUMO-ESTUDO-GABRIEL.md](RESUMO-ESTUDO-GABRIEL.md), com arquitetura, explicação da POO, tabelas, autenticação JWT, exemplo de cálculo e perguntas do professor.

**Nota:** caso já exista um H2 antigo, o novo cenário não substitui os dados anteriores. Feche o Quarkus e execute o script de backup `powershell -ExecutionPolicy Bypass -File .\scripts\ativar-cenario-gabriel.ps1` na raiz do projeto para regenerar o banco demonstrativo.
