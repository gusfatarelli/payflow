package br.com.fatarelli.payflow.conta;

import br.com.fatarelli.payflow.exception.RegraNegocioException;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "conta")
public class Conta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String titular;

    @Column(nullable = false, unique = true, length = 11)
    private String cpf;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal saldo;

    /**
     * Controle de concorrência otimista: o Hibernate inclui "where versao = ?" no UPDATE.
     * Se outra transação mexeu na conta antes, o update não acha a linha e lança
     * ObjectOptimisticLockingFailureException em vez de sobrescrever o saldo.
     */
    @Version
    private Long versao;

    @Column(name = "criada_em", nullable = false)
    private LocalDateTime criadaEm;

    protected Conta() {
    }

    public Conta(String titular, String cpf) {
        this.titular = titular;
        this.cpf = cpf;
        this.saldo = BigDecimal.ZERO.setScale(2);
        this.criadaEm = LocalDateTime.now();
    }

    public void depositar(BigDecimal valor) {
        validarValor(valor);
        saldo = saldo.add(valor);
    }

    public void sacar(BigDecimal valor) {
        validarValor(valor);
        if (saldo.compareTo(valor) < 0) {
            throw new SaldoInsuficienteException();
        }
        saldo = saldo.subtract(valor);
    }

    private void validarValor(BigDecimal valor) {
        if (valor == null || valor.signum() <= 0) {
            throw new RegraNegocioException("O valor precisa ser maior que zero");
        }
    }

    public Long getId() { return id; }
    public String getTitular() { return titular; }
    public String getCpf() { return cpf; }
    public BigDecimal getSaldo() { return saldo; }
    public Long getVersao() { return versao; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
}
