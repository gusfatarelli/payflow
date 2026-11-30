package br.com.fatarelli.payflow.transferencia;

import br.com.fatarelli.payflow.conta.ContaDtos.ContaResponse;
import br.com.fatarelli.payflow.conta.ContaDtos.DepositoRequest;
import br.com.fatarelli.payflow.conta.ContaDtos.NovaContaRequest;
import br.com.fatarelli.payflow.conta.ContaService;
import br.com.fatarelli.payflow.exception.ConflitoException;
import br.com.fatarelli.payflow.notificacao.NotificacaoService;
import br.com.fatarelli.payflow.transferencia.TransferenciaDtos.TransferenciaRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Roda contra Postgres, RabbitMQ e Redis de verdade.
 * No GitHub Actions eles sobem como "services" (ver .github/workflows/ci.yml).
 * Local: docker compose up -d e depois INTEGRACAO=true mvn test
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "INTEGRACAO", matches = "true")
class TransferenciaIntegracaoTest {

    @Autowired
    private ContaService contas;
    @Autowired
    private TransferenciaService transferencias;
    @Autowired
    private NotificacaoService notificacoes;

    @Test
    void mesmaRequisicaoEnviadaDuasVezesCobraUmaVezSo() {
        ContaResponse origem = novaConta(new BigDecimal("100.00"));
        ContaResponse destino = novaConta(BigDecimal.ZERO);
        String chave = UUID.randomUUID().toString();
        TransferenciaRequest pedido = new TransferenciaRequest(origem.id(), destino.id(), new BigDecimal("40.00"));

        var primeira = transferencias.transferir(chave, pedido);
        var segunda = transferencias.transferir(chave, pedido);

        assertThat(primeira.nova()).isTrue();
        assertThat(segunda.nova()).isFalse();
        assertThat(segunda.transferencia().id()).isEqualTo(primeira.transferencia().id());
        assertThat(contas.consultar(origem.id()).saldo()).isEqualByComparingTo("60.00");
        assertThat(contas.consultar(destino.id()).saldo()).isEqualByComparingTo("40.00");
    }

    @Test
    void transferenciasSimultaneasNaoCriamNemSomemComDinheiro() throws Exception {
        ContaResponse origem = novaConta(new BigDecimal("1000.00"));
        ContaResponse destino = novaConta(BigDecimal.ZERO);
        int quantidade = 20;

        ExecutorService pool = Executors.newFixedThreadPool(10);
        CountDownLatch largada = new CountDownLatch(1);
        AtomicInteger sucesso = new AtomicInteger();
        List<Future<?>> tarefas = new ArrayList<>();

        for (int i = 0; i < quantidade; i++) {
            tarefas.add(pool.submit(() -> {
                largada.await();
                try {
                    transferencias.transferir(UUID.randomUUID().toString(),
                            new TransferenciaRequest(origem.id(), destino.id(), new BigDecimal("10.00")));
                    sucesso.incrementAndGet();
                } catch (ConflitoException e) {
                    // aceitável: desistiu depois das tentativas, e nada foi debitado
                }
                return null;
            }));
        }
        largada.countDown(); // solta todas as threads ao mesmo tempo
        for (Future<?> tarefa : tarefas) {
            tarefa.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        BigDecimal saldoOrigem = contas.consultar(origem.id()).saldo();
        BigDecimal saldoDestino = contas.consultar(destino.id()).saldo();

        assertThat(sucesso.get()).isPositive();
        assertThat(saldoOrigem.add(saldoDestino)).isEqualByComparingTo("1000.00");
        assertThat(saldoDestino).isEqualByComparingTo(new BigDecimal("10.00").multiply(BigDecimal.valueOf(sucesso.get())));
    }

    @Test
    void notificacaoChegaPelaFila() throws Exception {
        ContaResponse origem = novaConta(new BigDecimal("50.00"));
        ContaResponse destino = novaConta(BigDecimal.ZERO);

        transferencias.transferir(UUID.randomUUID().toString(),
                new TransferenciaRequest(origem.id(), destino.id(), new BigDecimal("25.00")));

        // a notificação é assíncrona, então espera até 10s ela aparecer
        long limite = System.currentTimeMillis() + 10_000;
        while (notificacoes.daConta(destino.id()).isEmpty() && System.currentTimeMillis() < limite) {
            Thread.sleep(200);
        }
        assertThat(notificacoes.daConta(destino.id()))
                .singleElement()
                .satisfies(n -> assertThat(n.mensagem()).startsWith("Você recebeu"));
    }

    private ContaResponse novaConta(BigDecimal saldoInicial) {
        String cpf = String.valueOf(ThreadLocalRandom.current().nextLong(10_000_000_000L, 99_999_999_999L));
        ContaResponse conta = contas.abrir(new NovaContaRequest("Cliente Teste", cpf));
        if (saldoInicial.signum() > 0) {
            contas.depositar(conta.id(), new DepositoRequest(saldoInicial));
        }
        return conta;
    }
}
