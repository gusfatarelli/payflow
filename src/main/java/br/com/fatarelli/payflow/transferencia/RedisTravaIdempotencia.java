package br.com.fatarelli.payflow.transferencia;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class RedisTravaIdempotencia implements TravaIdempotencia {

    private static final String PREFIXO = "payflow:idempotencia:";

    private final StringRedisTemplate redis;

    public RedisTravaIdempotencia(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public boolean adquirir(String chave, Duration duracao) {
        // SET chave valor NX EX: só grava se ainda não existir, e expira sozinho
        // (se a aplicação cair no meio, a trava não fica presa pra sempre)
        Boolean conseguiu = redis.opsForValue().setIfAbsent(PREFIXO + chave, "processando", duracao);
        return Boolean.TRUE.equals(conseguiu);
    }

    @Override
    public void liberar(String chave) {
        redis.delete(PREFIXO + chave);
    }
}
