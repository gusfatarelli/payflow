package br.com.fatarelli.payflow.conta;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ContaRepository extends JpaRepository<Conta, Long> {

    boolean existsByCpf(String cpf);
}
