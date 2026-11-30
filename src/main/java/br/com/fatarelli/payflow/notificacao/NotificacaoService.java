package br.com.fatarelli.payflow.notificacao;

import br.com.fatarelli.payflow.transferencia.TransferenciaRealizada;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class NotificacaoService {

    private static final Logger log = LoggerFactory.getLogger(NotificacaoService.class);

    private final NotificacaoRepository repository;

    public NotificacaoService(NotificacaoRepository repository) {
        this.repository = repository;
    }

    /**
     * Chamado pelo consumidor da fila. O RabbitMQ pode entregar a mesma mensagem
     * mais de uma vez, então conferimos se já notificamos essa transferência.
     */
    @Transactional
    public void notificar(TransferenciaRealizada evento) {
        if (repository.existsByTransferenciaId(evento.transferenciaId())) {
            log.info("Transferência {} já notificada, ignorando mensagem repetida", evento.transferenciaId());
            return;
        }

        String valor = formatar(evento.valor());
        repository.save(new Notificacao(evento.contaOrigemId(), evento.transferenciaId(),
                "Você enviou " + valor + " para a conta " + evento.contaDestinoId()));
        repository.save(new Notificacao(evento.contaDestinoId(), evento.transferenciaId(),
                "Você recebeu " + valor + " da conta " + evento.contaOrigemId()));

        // aqui entraria o envio real (e-mail, push no celular...). Por enquanto fica registrado.
        log.info("Notificações da transferência {} geradas", evento.transferenciaId());
    }

    @Transactional(readOnly = true)
    public List<NotificacaoResponse> daConta(Long contaId) {
        return repository.findByContaIdOrderByCriadaEmDescIdDesc(contaId).stream()
                .map(n -> new NotificacaoResponse(n.getMensagem(), n.getCriadaEm()))
                .toList();
    }

    static String formatar(BigDecimal valor) {
        return NumberFormat.getCurrencyInstance(Locale.of("pt", "BR")).format(valor);
    }

    public record NotificacaoResponse(String mensagem, LocalDateTime criadaEm) {
    }
}
