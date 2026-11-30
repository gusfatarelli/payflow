package br.com.fatarelli.payflow.transferencia;

import br.com.fatarelli.payflow.exception.ConflitoException;
import br.com.fatarelli.payflow.exception.RegraNegocioException;
import br.com.fatarelli.payflow.transferencia.TransferenciaDtos.ItemExtrato;
import br.com.fatarelli.payflow.transferencia.TransferenciaDtos.Resultado;
import br.com.fatarelli.payflow.transferencia.TransferenciaDtos.TransferenciaRequest;
import br.com.fatarelli.payflow.transferencia.TransferenciaDtos.TransferenciaResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/**
 * Fluxo de uma transferência:
 *
 * 1. Já existe transferência com essa chave? Devolve ela (requisição repetida, não cobra de novo).
 * 2. Pega a trava da chave no Redis. Se outra requisição igual está rodando agora, responde 409.
 * 3. Executa a transferência numa transação. Se der conflito de versão (outra transferência
 *    mexeu na mesma conta ao mesmo tempo), tenta de novo até 3 vezes.
 * 4. Libera a trava.
 */
@Service
public class TransferenciaService {

    private static final Logger log = LoggerFactory.getLogger(TransferenciaService.class);
    static final int MAX_TENTATIVAS = 3;
    private static final Duration DURACAO_TRAVA = Duration.ofSeconds(30);

    private final TransferenciaRepository repository;
    private final ExecutorTransferencia executor;
    private final TravaIdempotencia trava;

    public TransferenciaService(TransferenciaRepository repository, ExecutorTransferencia executor,
                                TravaIdempotencia trava) {
        this.repository = repository;
        this.executor = executor;
        this.trava = trava;
    }

    public Resultado transferir(String chave, TransferenciaRequest dados) {
        validarChave(chave);

        Optional<Resultado> repetida = buscarRepetida(chave, dados);
        if (repetida.isPresent()) {
            return repetida.get();
        }

        if (!trava.adquirir(chave, DURACAO_TRAVA)) {
            throw new ConflitoException("Já tem uma transferência com essa chave sendo processada");
        }

        try {
            return new Resultado(executarComNovasTentativas(chave, dados), true);
        } catch (DataIntegrityViolationException e) {
            // corrida rara: a trava expirou e outra requisição gravou a mesma chave antes.
            // O UNIQUE do banco barrou a duplicada, então devolvemos a que ficou gravada.
            return buscarRepetida(chave, dados).orElseThrow(() -> e);
        } finally {
            trava.liberar(chave);
        }
    }

    public List<ItemExtrato> extrato(Long contaId) {
        return repository.extrato(contaId).stream()
                .map(t -> ItemExtrato.de(t, contaId))
                .toList();
    }

    private TransferenciaResponse executarComNovasTentativas(String chave, TransferenciaRequest dados) {
        for (int tentativa = 1; ; tentativa++) {
            try {
                return executor.executar(chave, dados);
            } catch (ObjectOptimisticLockingFailureException e) {
                log.warn("Conflito de concorrência na transferência {} (tentativa {}/{})", chave, tentativa, MAX_TENTATIVAS);
                if (tentativa >= MAX_TENTATIVAS) {
                    throw new ConflitoException("A conta está recebendo muitas operações agora. Tente de novo em instantes");
                }
            }
        }
    }

    private Optional<Resultado> buscarRepetida(String chave, TransferenciaRequest dados) {
        return repository.findByChaveIdempotencia(chave).map(existente -> {
            if (!existente.mesmosDados(dados.contaOrigemId(), dados.contaDestinoId(), dados.valor())) {
                throw new RegraNegocioException("Essa chave de idempotência já foi usada em outra transferência");
            }
            return new Resultado(TransferenciaResponse.de(existente), false);
        });
    }

    private void validarChave(String chave) {
        if (chave == null || chave.isBlank() || chave.length() > 64) {
            throw new RegraNegocioException("Envie o header Idempotency-Key com até 64 caracteres (ex: um UUID)");
        }
    }
}
