package br.com.fatarelli.payflow.conta;

import br.com.fatarelli.payflow.exception.RegraNegocioException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ContaTest {

    @Test
    void contaNovaComecaComSaldoZero() {
        Conta conta = new Conta("Maria Souza", "12345678901");
        assertThat(conta.getSaldo()).isEqualByComparingTo("0");
    }

    @Test
    void depositoESaqueAtualizamOSaldo() {
        Conta conta = new Conta("Maria Souza", "12345678901");

        conta.depositar(new BigDecimal("150.00"));
        conta.sacar(new BigDecimal("49.90"));

        assertThat(conta.getSaldo()).isEqualByComparingTo("100.10");
    }

    @Test
    void naoDeixaSacarMaisDoQueTem() {
        Conta conta = new Conta("Maria Souza", "12345678901");
        conta.depositar(new BigDecimal("10.00"));

        assertThatThrownBy(() -> conta.sacar(new BigDecimal("10.01")))
                .isInstanceOf(SaldoInsuficienteException.class);
        assertThat(conta.getSaldo()).isEqualByComparingTo("10.00");
    }

    @Test
    void valorZeroOuNegativoNaoPassa() {
        Conta conta = new Conta("Maria Souza", "12345678901");

        assertThatThrownBy(() -> conta.depositar(BigDecimal.ZERO)).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> conta.depositar(new BigDecimal("-5"))).isInstanceOf(RegraNegocioException.class);
    }
}
