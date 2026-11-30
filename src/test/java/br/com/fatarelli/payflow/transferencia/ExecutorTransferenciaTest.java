package br.com.fatarelli.payflow.transferencia;

import br.com.fatarelli.payflow.conta.Conta;
import br.com.fatarelli.payflow.conta.ContaRepository;
import br.com.fatarelli.payflow.conta.SaldoInsuficienteException;
import br.com.fatarelli.payflow.exception.RegraNegocioException;
import br.com.fatarelli.payflow.transferencia.TransferenciaDtos.TransferenciaRequest;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ExecutorTransferenciaTest {

    private final ContaRepository contas = mock(ContaRepository.class);
    private final TransferenciaRepository transferencias = mock(TransferenciaRepository.class);
    private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
    private final ExecutorTransferencia executor = new ExecutorTransferencia(contas, transferencias, eventos);

    @Test
    void debitaOrigemCreditaDestinoEPublicaEvento() {
        Conta ana = conta(1L, "100.00");
        Conta bruno = conta(2L, "0.00");
        when(contas.findById(1L)).thenReturn(Optional.of(ana));
        when(contas.findById(2L)).thenReturn(Optional.of(bruno));
        when(transferencias.save(any())).thenAnswer(inv -> inv.getArgument(0));

        executor.executar("chave-1", new TransferenciaRequest(1L, 2L, new BigDecimal("30.00")));

        assertThat(ana.getSaldo()).isEqualByComparingTo("70.00");
        assertThat(bruno.getSaldo()).isEqualByComparingTo("30.00");
        verify(eventos).publishEvent(any(TransferenciaRealizada.class));
    }

    @Test
    void semSaldoNadaEGravado() {
        when(contas.findById(1L)).thenReturn(Optional.of(conta(1L, "10.00")));
        when(contas.findById(2L)).thenReturn(Optional.of(conta(2L, "0.00")));

        assertThatThrownBy(() -> executor.executar("chave-2", new TransferenciaRequest(1L, 2L, new BigDecimal("30.00"))))
                .isInstanceOf(SaldoInsuficienteException.class);
        verify(transferencias, never()).save(any());
        verifyNoInteractions(eventos);
    }

    @Test
    void naoTransferePraMesmaConta() {
        assertThatThrownBy(() -> executor.executar("chave-3", new TransferenciaRequest(1L, 1L, BigDecimal.TEN)))
                .isInstanceOf(RegraNegocioException.class);
    }

    private Conta conta(Long id, String saldo) {
        Conta conta = new Conta("Titular " + id, String.format("%011d", id));
        ReflectionTestUtils.setField(conta, "id", id);
        if (new BigDecimal(saldo).signum() > 0) {
            conta.depositar(new BigDecimal(saldo));
        }
        return conta;
    }
}
