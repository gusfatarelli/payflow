package br.com.fatarelli.payflow.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "payflow.transferencias";
    public static final String ROUTING_KEY = "transferencia.realizada";
    public static final String FILA_NOTIFICACOES = "payflow.notificacoes";
    public static final String FILA_NOTIFICACOES_DLQ = "payflow.notificacoes.dlq";

    @Bean
    TopicExchange exchangeTransferencias() {
        return new TopicExchange(EXCHANGE);
    }

    // Se a mensagem falhar no consumidor, depois das tentativas ela vai pra DLQ em vez de sumir
    @Bean
    Queue filaNotificacoes() {
        return QueueBuilder.durable(FILA_NOTIFICACOES)
                .deadLetterExchange("")
                .deadLetterRoutingKey(FILA_NOTIFICACOES_DLQ)
                .build();
    }

    @Bean
    Queue filaNotificacoesDlq() {
        return QueueBuilder.durable(FILA_NOTIFICACOES_DLQ).build();
    }

    @Bean
    Binding bindingNotificacoes(Queue filaNotificacoes, TopicExchange exchangeTransferencias) {
        return BindingBuilder.bind(filaNotificacoes).to(exchangeTransferencias).with("transferencia.*");
    }

    // Mensagens em JSON (usando o ObjectMapper do Spring, que já entende LocalDateTime)
    @Bean
    MessageConverter conversorJson(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter conversor = new Jackson2JsonMessageConverter(objectMapper);
        conversor.setAlwaysConvertToInferredType(true);
        return conversor;
    }
}
