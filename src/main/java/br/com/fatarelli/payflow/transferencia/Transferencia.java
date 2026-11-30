package br.com.fatarelli.payflow.transferencia;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transferencia")
public class Transferencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "conta_origem_id", nullable = false)
    private Long contaOrigemId;

    @Column(name = "conta_destino_id", nullable = false)
    private Long contaDestinoId;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal valor;

    // UNIQUE no banco: é a garantia final de que a mesma requisição não vira duas transferências
    @Column(name = "chave_idempotencia", nullable = false, unique = true, length = 64)
    private String chaveIdempotencia;

    @Column(name = "criada_em", nullable = false)
    private LocalDateTime criadaEm;

    protected Transferencia() {
    }

    public Transferencia(Long contaOrigemId, Long contaDestinoId, BigDecimal valor, String chaveIdempotencia) {
        this.contaOrigemId = contaOrigemId;
        this.contaDestinoId = contaDestinoId;
        this.valor = valor;
        this.chaveIdempotencia = chaveIdempotencia;
        this.criadaEm = LocalDateTime.now();
    }

    /**
     * Usado quando chega a mesma chave de novo: confere se o cliente mandou os mesmos dados.
     */
    public boolean mesmosDados(Long origem, Long destino, BigDecimal outroValor) {
        return contaOrigemId.equals(origem)
                && contaDestinoId.equals(destino)
                && valor.compareTo(outroValor) == 0;
    }

    public Long getId() { return id; }
    public Long getContaOrigemId() { return contaOrigemId; }
    public Long getContaDestinoId() { return contaDestinoId; }
    public BigDecimal getValor() { return valor; }
    public String getChaveIdempotencia() { return chaveIdempotencia; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
}
