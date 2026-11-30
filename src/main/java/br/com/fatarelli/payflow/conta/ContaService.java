package br.com.fatarelli.payflow.conta;

import br.com.fatarelli.payflow.conta.ContaDtos.ContaResponse;
import br.com.fatarelli.payflow.conta.ContaDtos.DepositoRequest;
import br.com.fatarelli.payflow.conta.ContaDtos.NovaContaRequest;
import br.com.fatarelli.payflow.exception.NaoEncontradoException;
import br.com.fatarelli.payflow.exception.RegraNegocioException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContaService {

    private final ContaRepository repository;

    public ContaService(ContaRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public ContaResponse abrir(NovaContaRequest dados) {
        if (repository.existsByCpf(dados.cpf())) {
            throw new RegraNegocioException("Já existe uma conta para esse CPF");
        }
        Conta conta = repository.save(new Conta(dados.titular().trim(), dados.cpf()));
        return ContaResponse.de(conta);
    }

    @Transactional(readOnly = true)
    public ContaResponse consultar(Long id) {
        return ContaResponse.de(buscar(id));
    }

    @Transactional
    public ContaResponse depositar(Long id, DepositoRequest dados) {
        Conta conta = buscar(id);
        conta.depositar(dados.valor());
        return ContaResponse.de(conta);
    }

    Conta buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Conta " + id + " não encontrada"));
    }
}
