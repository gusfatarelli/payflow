package br.com.fatarelli.payflow.notificacao;

import br.com.fatarelli.payflow.config.RabbitConfig;
import br.com.fatarelli.payflow.transferencia.TransferenciaRealizada;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Manda o evento pra fila só DEPOIS do commit. Se mandasse antes e a transação
 * desse rollback, o cliente receberia aviso de uma transferência que não aconteceu.
 */
@Component
public class NotificacaoPublisher {

    private static final Logger log = LoggerFactory.getLogger(NotificacaoPublisher.class);

    private final RabbitTemplate rabbit;

    public NotificacaoPublisher(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publicar(TransferenciaRealizada evento) {
        try {
            rabbit.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.ROUTING_KEY, evento);
        } catch (AmqpException e) {
            // A transferência já foi gravada, então não dá pra desfazer por causa da notificação.
            // Limitação conhecida: aqui o aviso se perde. A solução completa é o padrão Outbox (ver README).
            log.error("Não consegui publicar a notificação da transferência {}", evento.transferenciaId(), e);
        }
    }
}
