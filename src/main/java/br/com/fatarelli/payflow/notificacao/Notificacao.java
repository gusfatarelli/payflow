package br.com.fatarelli.payflow.notificacao;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "notificacao")
public class Notificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "conta_id", nullable = false)
    private Long contaId;

    @Column(name = "transferencia_id", nullable = false)
    private Long transferenciaId;

    @Column(nullable = false, length = 255)
    private String mensagem;

    @Column(name = "criada_em", nullable = false)
    private LocalDateTime criadaEm;

    protected Notificacao() {
    }

    public Notificacao(Long contaId, Long transferenciaId, String mensagem) {
        this.contaId = contaId;
        this.transferenciaId = transferenciaId;
        this.mensagem = mensagem;
        this.criadaEm = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getContaId() { return contaId; }
    public Long getTransferenciaId() { return transferenciaId; }
    public String getMensagem() { return mensagem; }
    public LocalDateTime getCriadaEm() { return criadaEm; }
}
