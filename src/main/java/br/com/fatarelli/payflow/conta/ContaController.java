package br.com.fatarelli.payflow.conta;

import br.com.fatarelli.payflow.conta.ContaDtos.ContaResponse;
import br.com.fatarelli.payflow.conta.ContaDtos.DepositoRequest;
import br.com.fatarelli.payflow.conta.ContaDtos.NovaContaRequest;
import br.com.fatarelli.payflow.notificacao.NotificacaoService;
import br.com.fatarelli.payflow.notificacao.NotificacaoService.NotificacaoResponse;
import br.com.fatarelli.payflow.transferencia.TransferenciaDtos.ItemExtrato;
import br.com.fatarelli.payflow.transferencia.TransferenciaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/contas")
@Tag(name = "Contas")
public class ContaController {

    private final ContaService contaService;
    private final TransferenciaService transferenciaService;
    private final NotificacaoService notificacaoService;

    public ContaController(ContaService contaService, TransferenciaService transferenciaService,
                           NotificacaoService notificacaoService) {
        this.contaService = contaService;
        this.transferenciaService = transferenciaService;
        this.notificacaoService = notificacaoService;
    }

    @PostMapping
    @Operation(summary = "Abre uma conta com saldo zero")
    public ResponseEntity<ContaResponse> abrir(@RequestBody @Valid NovaContaRequest dados) {
        ContaResponse conta = contaService.abrir(dados);
        return ResponseEntity.created(URI.create("/api/contas/" + conta.id())).body(conta);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta a conta e o saldo")
    public ContaResponse consultar(@PathVariable Long id) {
        return contaService.consultar(id);
    }

    @PostMapping("/{id}/depositos")
    @Operation(summary = "Deposita um valor na conta")
    public ContaResponse depositar(@PathVariable Long id, @RequestBody @Valid DepositoRequest dados) {
        return contaService.depositar(id, dados);
    }

    @GetMapping("/{id}/extrato")
    @Operation(summary = "Transferências enviadas e recebidas, da mais recente pra mais antiga")
    public List<ItemExtrato> extrato(@PathVariable Long id) {
        contaService.consultar(id); // garante 404 se a conta não existir
        return transferenciaService.extrato(id);
    }

    @GetMapping("/{id}/notificacoes")
    @Operation(summary = "Notificações geradas pela fila (chegam alguns milissegundos depois da transferência)")
    public List<NotificacaoResponse> notificacoes(@PathVariable Long id) {
        return notificacaoService.daConta(id);
    }
}
