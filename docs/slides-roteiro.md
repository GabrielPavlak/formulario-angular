# Apresentação — Banco Escola (15 slides)

**Gabriel Pavlak · SETREM · Prof. Tiago Luis Cesa Seibel**

O arquivo PowerPoint editável foi gerado com **15 slides e notas de fala**. A fonte textual da apresentação, para consulta e reprodução da explicação, está abaixo. Para obter o arquivo `.pptx` diretamente, consulte o anexo disponibilizado na conversa da entrega (o repositório GitHub armazena esta versão textual).

1. **Capa:** Banco Escola; Quarkus, Angular e PostgreSQL; Gabriel Pavlak.
2. **O problema e a solução:** da planilha de gastos ao sistema de gestão financeira.
3. **Requisitos da avaliação:** contas, categorias, transações, transferências, painel, autenticação.
4. **Arquitetura:** navegador Angular → API REST Quarkus → PostgreSQL.
5. **Modelo de dados:** Usuario, Conta, Categoria, Transacao; chaves e relacionamentos.
6. **POO — Encapsulamento:** Usuario.senhaHash privado, definirSenha, senhaConfere.
7. **POO — Herança:** entidades estendendo PanacheEntity.
8. **POO — Responsabilidades:** controllers, services, entidades e DTOs record.
9. **Cálculo de saldo:** saldo inicial + entradas − saídas; BigDecimal.
10. **Transferências:** débito + crédito atômicos; total geral conservado.
11. **Segurança:** JWT assinado no cookie HttpOnly, SameSite Strict, expiração e isolamento.
12. **Telas principais:** login, painel, cadastros, transações, filtros, transferir.
13. **Testes e qualidade:** autenticação, isolamento, valor inválido, transferência, CSV.
14. **Demonstração:** login → contas → categorias → lançamentos → filtros → transferência → código.
15. **Conclusão:** POO aplicada a problema cotidiano e perguntas.

## Observações para a fala

O sistema é **uma simulação**, sem movimentação bancária real. Cada linha da planilha representa uma transação. `Conta.saldo()` é calculado a partir do saldo inicial e do histórico, e transferências internas são excluídas do resumo de receitas/despesas mensais. `@Transactional` impede registrar só uma metade da transferência. O dono dos dados é determinado pelo `sub` do JWT, nunca enviado pelo frontend.

É obrigatório conferir o projeto rodando localmente e mostrar no F12 o atributo HttpOnly do cookie, sem mostrar senhas ou segredos. Prints anteriores gerados por IA não comprovam execução do sistema.
