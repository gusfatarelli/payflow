package br.com.fatarelli.payflow.conta;

import br.com.fatarelli.payflow.exception.RegraNegocioException;

public class SaldoInsuficienteException extends RegraNegocioException {

    public SaldoInsuficienteException() {
        super("Saldo insuficiente para essa operação");
    }
}
