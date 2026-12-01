# PayFlow

Carteira digital simples: abrir conta, depositar e transferir dinheiro entre contas. O foco do projeto não é a quantidade de telas ou rotas, e sim fazer a parte difícil de uma transferência direito:

- **não cobrar duas vezes** quando o app reenvia a mesma requisição (rede caiu, usuário clicou duas vezes);
- **não perder nem criar dinheiro** quando várias transferências mexem na mesma conta ao mesmo tempo;
- **avisar o cliente sem travar a transferência**, mandando a notificação por fila.

São os problemas que aparecem em teste técnico de fintech, e quis resolver cada um de um jeito que eu consiga explicar linha por linha.

![Fluxo de uma transferência no PayFlow](docs/imagens/1-fluxo-transferencia.jpg)

## Tecnologias

Java 21, Spring Boot 3.4, Spring Data JPA, PostgreSQL, Flyway, RabbitMQ, Redis, JUnit 5 + Mockito, Docker Compose e GitHub Actions.

## Como rodar

Sobe Postgres, RabbitMQ e Redis:

```bash
docker compose up -d
```

Depois a aplicação:

```bash
mvn spring-boot:run
```

A API fica em `http://localhost:8081` e o Swagger em `http://localhost:8081/swagger-ui.html`. O painel do RabbitMQ fica em `http://localhost:15672` (guest / guest), dá pra ver as mensagens passando pela fila `payflow.notificacoes`.

### Testando na mão

```bash
# abre duas contas
curl -X POST localhost:8081/api/contas -H "Content-Type: application/json" \
  -d '{"titular": "Ana Lima", "cpf": "12345678901"}'
curl -X POST localhost:8081/api/contas -H "Content-Type: application/json" \
  -d '{"titular": "Bruno Reis", "cpf": "98765432100"}'

# deposita 100 na conta 1
curl -X POST localhost:8081/api/contas/1/depositos -H "Content-Type: application/json" -d '{"valor": 100}'

# transfere 30 da conta 1 pra 2. Rode o mesmo comando duas vezes:
# a primeira responde 201, a segunda 200 com a mesma transferência, e o saldo só cai uma vez
curl -i -X POST localhost:8081/api/transferencias \
  -H "Content-Type: application/json" -H "Idempotency-Key: pedido-123" \
  -d '{"contaOrigemId": 1, "contaDestinoId": 2, "valor": 30}'

# notificações geradas pelo consumidor da fila
curl localhost:8081/api/contas/2/notificacoes
```

### Testes

```bash
mvn test                          # unitários (não precisa de Docker)
INTEGRACAO=true mvn test          # inclui os de integração (precisa do docker compose rodando)
```

No GitHub Actions os dois rodam a cada push, com Postgres, RabbitMQ e Redis subindo como serviços do workflow.

## Como cada problema foi resolvido

### Transação ACID

Débito na origem, crédito no destino e o registro da transferência acontecem dentro de um único `@Transactional` (classe `ExecutorTransferencia`). Se qualquer passo falhar, por exemplo saldo insuficiente, nada fica gravado. O banco ainda tem um `CHECK (saldo >= 0)` como segunda proteção.

### Idempotência

Toda transferência exige o header `Idempotency-Key`, um valor único gerado pelo cliente (normalmente um UUID). São três camadas:

1. Antes de tudo, procura no banco se já existe transferência com essa chave. Se existir e os dados forem iguais, devolve a mesma resposta com status 200, sem mexer no saldo. Se os dados forem diferentes, responde 422.
2. Se não existir, pega uma trava no Redis (`SET chave NX EX 30`). Isso cobre o caso de duas requisições iguais chegando **ao mesmo tempo**, antes de qualquer uma ter gravado. A segunda recebe 409.
3. A coluna `chave_idempotencia` é `UNIQUE`. Se mesmo assim duas passarem (trava expirou, por exemplo), o banco barra a segunda.

### Concorrência (optimistic locking)

A entidade `Conta` tem um campo `@Version`. Quando duas transferências leem o mesmo saldo e tentam salvar, o Hibernate faz `UPDATE ... WHERE id = ? AND versao = ?`. A segunda não encontra a versão que leu e falha com `ObjectOptimisticLockingFailureException` em vez de sobrescrever o saldo da primeira.

O `TransferenciaService` pega esse erro e tenta de novo até 3 vezes, cada vez numa transação nova (por isso o executor é um bean separado: chamada interna na mesma classe não passa pelo proxy do Spring). Se continuar dando conflito, responde 409 e nada é debitado.

O teste `transferenciasSimultaneasNaoCriamNemSomemComDinheiro` dispara 20 transferências ao mesmo tempo da mesma conta e confere que a soma dos saldos continua igual.

Escolhi o lock otimista em vez de `SELECT ... FOR UPDATE` (pessimista) porque em uma carteira a maioria das contas não recebe operações simultâneas, então não faz sentido travar a linha toda vez.

### Notificação assíncrona

Depois que a transação faz commit, um `@TransactionalEventListener(AFTER_COMMIT)` publica o evento `TransferenciaRealizada` na exchange `payflow.transferencias`. O consumidor da fila `payflow.notificacoes` gera as mensagens "Você enviou..." e "Você recebeu...".

Publicar só depois do commit evita avisar o cliente de uma transferência que sofreu rollback. O consumidor também é idempotente (o RabbitMQ pode entregar a mesma mensagem duas vezes) e, se falhar 3 vezes, a mensagem vai para uma DLQ em vez de se perder.

## Limitações que conheço

- Se o RabbitMQ estiver fora do ar no momento do commit, a notificação daquela transferência se perde (a transferência em si fica certa). O jeito completo de resolver é o padrão **Transactional Outbox**: gravar o evento numa tabela na mesma transação e ter um processo que lê essa tabela e publica. É o próximo passo do projeto.
- Não tem autenticação, para manter o foco na parte transacional. Num sistema real cada cliente só poderia transferir da própria conta.
- Depósito não usa idempotência, já que aqui ele serve só pra colocar saldo nas contas de teste.

## Estrutura

```
src/main/java/br/com/fatarelli/payflow
├── conta          entidade com @Version, depósito, consulta, extrato
├── transferencia  fluxo de idempotência, retentativa e a transação em si
├── notificacao    publisher (após commit), listener da fila, consulta
├── config         RabbitMQ (exchange, fila, DLQ) e Swagger
└── exception      erros padronizados (404, 409, 422, 400)
```

---

Feito por Gustavo Fatarelli · [LinkedIn](https://www.linkedin.com/in/gustavo-fatarelli/)
