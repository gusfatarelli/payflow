package br.com.fatarelli.payflow.transferencia;

import br.com.fatarelli.payflow.exception.ConflitoException;
import br.com.fatarelli.payflow.exception.RegraNegocioException;
import br.com.fatarelli.payflow.transferencia.TransferenciaDtos.Resultado;
import br.com.fatarelli.payflow.transferencia.TransferenciaDtos.TransferenciaRequest;
import br.com.fatarelli.payflow.transferencia.TransferenciaDtos.TransferenciaResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferenciaServiceTest {

    @Mock
    private TransferenciaRepository repository;
    @Mock
    private ExecutorTransferencia executor;
    @Mock
    private TravaIdempotencia trava;

    private TransferenciaService service;

    private final TransferenciaRequest pedido = new TransferenciaRequest(1L, 2L, new BigDecimal("50.00"));
    private final TransferenciaResponse feita = new TransferenciaResponse(10L, 1L, 2L, new BigDecimal("50.00"), LocalDateTime.now());

    @BeforeEach
    void setUp() {
        service = new TransferenciaService(repository, executor, trava);
    }

    @Test
    void transferenciaNovaExecutaELiberaATrava() {
        when(repository.findByChaveIdempotencia("abc")).thenReturn(Optional.empty());
        when(trava.adquirir(eq("abc"), any())).thenReturn(true);
        when(executor.executar("abc", pedido)).thenReturn(feita);

        Resultado resultado = service.transferir("abc", pedido);

        assertThat(resultado.nova()).isTrue();
        assertThat(resultado.transferencia().id()).isEqualTo(10L);
        verify(trava).liberar("abc");
    }

    @Test
    void mesmaChaveComMesmosDadosDevolveAPrimeiraSemCobrarDeNovo() {
        Transferencia existente = new Transferencia(1L, 2L, new BigDecimal("50.00"), "abc");
        when(repository.findByChaveIdempotencia("abc")).thenReturn(Optional.of(existente));

        Resultado resultado = service.transferir("abc", pedido);

        assertThat(resultado.nova()).isFalse();
        verifyNoInteractions(executor, trava);
    }

    @Test
    void mesmaChaveComDadosDiferentesERecusada() {
        Transferencia existente = new Transferencia(1L, 2L, new BigDecimal("999.00"), "abc");
        when(repository.findByChaveIdempotencia("abc")).thenReturn(Optional.of(existente));

        assertThatThrownBy(() -> service.transferir("abc", pedido))
                .isInstanceOf(RegraNegocioException.class);
        verifyNoInteractions(executor);
    }

    @Test
    void requisicaoIgualEmAndamentoRecebeConflito() {
        when(repository.findByChaveIdempotencia("abc")).thenReturn(Optional.empty());
        when(trava.adquirir(eq("abc"), any())).thenReturn(false);

        assertThatThrownBy(() -> service.transferir("abc", pedido))
                .isInstanceOf(ConflitoException.class);
        verifyNoInteractions(executor);
        verify(trava, never()).liberar(any());
    }

    @Test
    void conflitoDeVersaoTentaDeNovo() {
        when(repository.findByChaveIdempotencia("abc")).thenReturn(Optional.empty());
        when(trava.adquirir(eq("abc"), any())).thenReturn(true);
        when(executor.executar("abc", pedido))
                .thenThrow(new ObjectOptimisticLockingFailureException("Conta", 1L))
                .thenReturn(feita);

        Resultado resultado = service.transferir("abc", pedido);

        assertThat(resultado.nova()).isTrue();
        verify(executor, times(2)).executar("abc", pedido);
    }

    @Test
    void desistePorConflitoDepoisDoLimiteDeTentativas() {
        when(repository.findByChaveIdempotencia("abc")).thenReturn(Optional.empty());
        when(trava.adquirir(eq("abc"), any())).thenReturn(true);
        when(executor.executar("abc", pedido)).thenThrow(new ObjectOptimisticLockingFailureException("Conta", 1L));

        assertThatThrownBy(() -> service.transferir("abc", pedido))
                .isInstanceOf(ConflitoException.class);
        verify(executor, times(TransferenciaService.MAX_TENTATIVAS)).executar("abc", pedido);
        verify(trava).liberar("abc");
    }

    @Test
    void semChaveDeIdempotenciaNaoProcessa() {
        assertThatThrownBy(() -> service.transferir(" ", pedido))
                .isInstanceOf(RegraNegocioException.class);
        verifyNoInteractions(repository, executor, trava);
    }
}
