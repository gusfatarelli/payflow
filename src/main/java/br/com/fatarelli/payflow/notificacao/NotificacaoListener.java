package br.com.fatarelli.payflow.notificacao;

import br.com.fatarelli.payflow.config.RabbitConfig;
import br.com.fatarelli.payflow.transferencia.TransferenciaRealizada;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class NotificacaoListener {

    private final NotificacaoService service;

    public NotificacaoListener(NotificacaoService service) {
        this.service = service;
    }

    @RabbitListener(queues = RabbitConfig.FILA_NOTIFICACOES)
    public void receber(TransferenciaRealizada evento) {
        service.notificar(evento);
    }
}
