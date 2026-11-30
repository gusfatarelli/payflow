package br.com.fatarelli.payflow.transferencia;

import br.com.fatarelli.payflow.conta.Conta;
import br.com.fatarelli.payflow.conta.ContaRepository;
import br.com.fatarelli.payflow.exception.NaoEncontradoException;
import br.com.fatarelli.payflow.exception.RegraNegocioException;
import br.com.fatarelli.payflow.transferencia.TransferenciaDtos.TransferenciaRequest;
import br.com.fatarelli.payflow.transferencia.TransferenciaDtos.TransferenciaResponse;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Faz a transferência de fato, dentro de UMA transação:
 * debita a origem, credita o destino e grava o registro.
 * Se qualquer passo falhar, nada é salvo (é o "A" de ACID).
 *
 * Fica separado do TransferenciaService porque a nova tentativa em caso de conflito
 * precisa abrir uma transação nova a cada vez, e isso só funciona chamando outro bean
 * (chamada interna na mesma classe não passa pelo proxy do @Transactional).
 */
@Component
public class ExecutorTransferencia {

    private final ContaRepository contas;
    private final TransferenciaRepository transferencias;
    private final ApplicationEventPublisher eventos;

    public ExecutorTransferencia(ContaRepository contas, TransferenciaRepository transferencias,
                                 ApplicationEventPublisher eventos) {
        this.contas = contas;
        this.transferencias = transferencias;
        this.eventos = eventos;
    }

    @Transactional
    public TransferenciaResponse executar(String chave, TransferenciaRequest dados) {
        if (dados.contaOrigemId().equals(dados.contaDestinoId())) {
            throw new RegraNegocioException("A conta de origem e a de destino são a mesma");
        }

        Conta origem = buscar(dados.contaOrigemId());
        Conta destino = buscar(dados.contaDestinoId());

        origem.sacar(dados.valor());
        destino.depositar(dados.valor());

        Transferencia transferencia = transferencias.save(
                new Transferencia(origem.getId(), destino.getId(), dados.valor(), chave));

        // só vai pra fila depois do commit (ver NotificacaoPublisher)
        eventos.publishEvent(new TransferenciaRealizada(transferencia.getId(), origem.getId(),
                destino.getId(), transferencia.getValor(), transferencia.getCriadaEm()));

        return TransferenciaResponse.de(transferencia);
    }

    private Conta buscar(Long id) {
        return contas.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Conta " + id + " não encontrada"));
    }
}
