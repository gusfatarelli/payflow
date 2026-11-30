package br.com.fatarelli.payflow.conta;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Records de entrada e saída das rotas de conta, juntos num arquivo só pra não espalhar.
 */
public final class ContaDtos {

    private ContaDtos() {
    }

    public record NovaContaRequest(
            @NotBlank(message = "informe o nome do titular")
            @Size(max = 120)
            String titular,

            @NotBlank(message = "informe o CPF")
            @Pattern(regexp = "\\d{11}", message = "o CPF deve ter 11 números, sem ponto e traço")
            String cpf
    ) {
    }

    public record DepositoRequest(
            @NotNull(message = "informe o valor")
            @DecimalMin(value = "0.01", message = "o valor mínimo é R$ 0,01")
            @Digits(integer = 13, fraction = 2, message = "use no máximo 2 casas decimais")
            BigDecimal valor
    ) {
    }

    public record ContaResponse(Long id, String titular, String cpfMascarado, BigDecimal saldo,
                                LocalDateTime criadaEm) {

        public static ContaResponse de(Conta conta) {
            return new ContaResponse(conta.getId(), conta.getTitular(), mascarar(conta.getCpf()),
                    conta.getSaldo(), conta.getCriadaEm());
        }

        // não devolve o CPF inteiro na resposta: ***.456.789-**
        private static String mascarar(String cpf) {
            return "***." + cpf.substring(3, 6) + "." + cpf.substring(6, 9) + "-**";
        }
    }
}
