package br.com.fatarelli.payflow.transferencia;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class TransferenciaDtos {

    private TransferenciaDtos() {
    }

    public record TransferenciaRequest(
            @NotNull(message = "informe a conta de origem")
            Long contaOrigemId,

            @NotNull(message = "informe a conta de destino")
            Long contaDestinoId,

            @NotNull(message = "informe o valor")
            @DecimalMin(value = "0.01", message = "o valor mínimo é R$ 0,01")
            @Digits(integer = 13, fraction = 2, message = "use no máximo 2 casas decimais")
            BigDecimal valor
    ) {
    }

    public record TransferenciaResponse(Long id, Long contaOrigemId, Long contaDestinoId,
                                        BigDecimal valor, LocalDateTime criadaEm) {

        public static TransferenciaResponse de(Transferencia t) {
            return new TransferenciaResponse(t.getId(), t.getContaOrigemId(), t.getContaDestinoId(),
                    t.getValor(), t.getCriadaEm());
        }
    }

    /**
     * nova = false quando a resposta veio de uma requisição repetida (mesma chave).
     * O controller usa isso pra devolver 201 ou 200.
     */
    public record Resultado(TransferenciaResponse transferencia, boolean nova) {
    }

    public record ItemExtrato(Long transferenciaId, String tipo, Long outraContaId,
                              BigDecimal valor, LocalDateTime data) {

        public static ItemExtrato de(Transferencia t, Long contaId) {
            boolean enviada = t.getContaOrigemId().equals(contaId);
            return new ItemExtrato(
                    t.getId(),
                    enviada ? "ENVIADA" : "RECEBIDA",
                    enviada ? t.getContaDestinoId() : t.getContaOrigemId(),
                    enviada ? t.getValor().negate() : t.getValor(),
                    t.getCriadaEm());
        }
    }
}
