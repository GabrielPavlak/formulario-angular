# Checklist para validar o Banco Escola no notebook

Execute os comandos do README e marque cada teste após ver o resultado real no navegador.

- [ ] O Quarkus responde a `http://127.0.0.1:8080/api/health`.
- [ ] O Angular abre em `http://127.0.0.1:4200`.
- [ ] Cadastro novo cria usuário com categorias padrão.
- [ ] Sem login, `GET /api/contas` devolve **401**.
- [ ] Login correto funciona e senha errada mostra mensagem genérica.
- [ ] F12 → Application → Cookies: o cookie `be_token` aparece como **HttpOnly** e **SameSite Strict**.
- [ ] Conta A (R$ 500,00 iniciais) e Conta B (R$ 0,00 iniciais) são criadas.
- [ ] Categoria Alimentação (Saída) é criada; PUT renomeia e DELETE funciona quando vazia.
- [ ] Despesa de R$ 125,50 é registrada na Conta A.
- [ ] Extrato filtra pela Conta A **e** categoria Alimentação ao mesmo tempo.
- [ ] Uma entrada de R$ 100,00 é registrada; saldo muda corretamente.
- [ ] Editar e excluir transação recalcula o saldo.
- [ ] Transferência de R$ 50,00 debita A e credita B, sem alterar saldo geral.
- [ ] Reenviar transferência com a mesma chave não duplica os lançamentos.
- [ ] Despesa acima do saldo é rejeitada (422), sem alterar registros.
- [ ] Excluir conta ou categoria com transações é rejeitado (422).
- [ ] Outro usuário não enxerga contas, categorias nem transações desse usuário; ID estrangeiro resulta em 404.
- [ ] Resumo mensal não inclui transferências internas como receitas ou despesas.
- [ ] Exportação baixa arquivo .csv com separador `;`, reais com vírgula e datas brasileiras.
- [ ] Sair apaga o cookie de sessão; voltar a rotas privadas exige novo login.
- [ ] `npm run check` termina com testes sem falhas.
- [ ] Fazer prints reais de Início, Contas, Extrato e Transferências para a apresentação.

Registre qualquer diferença entre o esperado e o observado e corrija antes da avaliação.
