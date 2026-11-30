package br.com.fatarelli.payflow.transferencia;

import java.time.Duration;

/**
 * Trava curta por chave de idempotência. Evita que duas requisições iguais
 * (ex: o app reenviou porque a rede caiu) sejam processadas ao mesmo tempo.
 */
public interface TravaIdempotencia {

    /** @return true se conseguiu a trava, false se outra requisição já está com ela */
    boolean adquirir(String chave, Duration duracao);

    void liberar(String chave);
}
