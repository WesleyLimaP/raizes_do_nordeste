package com.uninter.raiazesdonordeste.pagamento.api.controller;

import com.uninter.raiazesdonordeste.pagamento.api.model.dto.response.CheckoutSessionResponse;
import com.uninter.raiazesdonordeste.pagamento.domain.service.PagamentoService;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/pagamentos")
public class PagamentoController {
    private final PagamentoService pagamentoService;

    public PagamentoController(PagamentoService pagamentoService) {
        this.pagamentoService = pagamentoService;
    }

    @PostMapping("/checkout")
    public ResponseEntity<CheckoutSessionResponse> createCheckout(@RequestParam Long pedidoId) {
        return ResponseEntity.ok(pagamentoService.createCheckoutSession(pedidoId));
    }

    @PostMapping(value = "/webhook", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> webhook(@RequestBody String payload,
                                        @RequestHeader("Stripe-Signature") String signature) {
        pagamentoService.handleWebhook(payload, signature);
        return ResponseEntity.ok().build();
    }
}
