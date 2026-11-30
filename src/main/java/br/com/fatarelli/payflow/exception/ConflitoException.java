package br.com.fatarelli.payflow.exception;

/**
 * Usada quando a operação não pode ser feita agora por causa de outra em andamento
 * (mesma chave de idempotência sendo processada, ou conta disputada por várias transferências).
 * O cliente pode tentar de novo.
 */
public class ConflitoException extends RuntimeException {

    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
