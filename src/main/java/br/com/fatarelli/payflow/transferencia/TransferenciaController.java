package br.com.fatarelli.payflow.transferencia;

import br.com.fatarelli.payflow.transferencia.TransferenciaDtos.Resultado;
import br.com.fatarelli.payflow.transferencia.TransferenciaDtos.TransferenciaRequest;
import br.com.fatarelli.payflow.transferencia.TransferenciaDtos.TransferenciaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transferencias")
@Tag(name = "Transferências")
public class TransferenciaController {

    private final TransferenciaService service;

    public TransferenciaController(TransferenciaService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Transfere entre contas. Reenviar com a mesma Idempotency-Key não cobra duas vezes")
    public ResponseEntity<TransferenciaResponse> transferir(@RequestHeader("Idempotency-Key") String chave,
                                                            @RequestBody @Valid TransferenciaRequest dados) {
        Resultado resultado = service.transferir(chave, dados);
        HttpStatus status = resultado.nova() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(resultado.transferencia());
    }
}
