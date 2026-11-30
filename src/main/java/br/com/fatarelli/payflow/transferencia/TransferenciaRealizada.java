package br.com.fatarelli.payflow.transferencia;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Evento publicado depois que a transferência é gravada.
 * É o que vai pra fila do RabbitMQ.
 */
public record TransferenciaRealizada(
        Long transferenciaId,
        Long contaOrigemId,
        Long contaDestinoId,
        BigDecimal valor,
        LocalDateTime criadaEm
) {
}
