package br.com.fatarelli.payflow.transferencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TransferenciaRepository extends JpaRepository<Transferencia, Long> {

    Optional<Transferencia> findByChaveIdempotencia(String chave);

    @Query("""
            select t from Transferencia t
            where t.contaOrigemId = :contaId or t.contaDestinoId = :contaId
            order by t.criadaEm desc, t.id desc
            """)
    List<Transferencia> extrato(@Param("contaId") Long contaId);
}
