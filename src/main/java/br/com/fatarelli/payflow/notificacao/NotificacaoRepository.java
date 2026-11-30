package br.com.fatarelli.payflow.notificacao;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {

    List<Notificacao> findByContaIdOrderByCriadaEmDescIdDesc(Long contaId);

    boolean existsByTransferenciaId(Long transferenciaId);
}
