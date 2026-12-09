package com.uninter.raiazesdonordeste.pagamento.domain.service;

import com.stripe.model.Charge;
import com.stripe.model.Event;
import com.stripe.model.PaymentIntent;
import com.stripe.model.StripeObject;
import com.stripe.model.checkout.Session;
import com.stripe.exception.StripeException;
import com.stripe.net.RequestOptions;
import com.stripe.net.Webhook;
import com.stripe.param.checkout.SessionCreateParams;
import com.uninter.raiazesdonordeste.pagamento.api.model.dto.response.CheckoutSessionResponse;
import com.uninter.raiazesdonordeste.pagamento.domain.model.Pagamento;
import com.uninter.raiazesdonordeste.pagamento.domain.repository.PagamentoRepository;
import com.uninter.raiazesdonordeste.pedido.domain.events.PedidoAguardandoPagamentoEvent;
import com.uninter.raiazesdonordeste.pedido.domain.events.PedidoCanceladoEvent;
import com.uninter.raiazesdonordeste.pedido.domain.events.PedidoConfirmadoEvent;
import com.uninter.raiazesdonordeste.pedido.domain.model.ItemPedido;
import com.uninter.raiazesdonordeste.pedido.domain.model.Pedido;
import com.uninter.raiazesdonordeste.pedido.domain.model.StatusPedido;
import com.uninter.raiazesdonordeste.pedido.domain.repository.PedidoRepository;
import com.uninter.raiazesdonordeste.pedido.exceptions.PedidoNotFoundException;
import com.uninter.raiazesdonordeste.estoque.domain.service.EstoqueService;
import com.uninter.raiazesdonordeste.fidelidade.domain.service.FidelidadeEstornoService;
import com.uninter.raiazesdonordeste.usuario.domain.events.AuditoriaEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.RoundingMode;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PagamentoService {
    private static final Logger log = LoggerFactory.getLogger(PagamentoService.class);

    private final PagamentoRepository pagamentoRepository;
    private final PedidoRepository pedidoRepository;
    private final String stripeSecretKey;
    private final String stripeWebhookSecret;
    private final String checkoutSuccessUrl;
    private final String checkoutCancelUrl;
    private final ApplicationEventPublisher eventPublisher;
    private final EstoqueService estoqueService;
    private final FidelidadeEstornoService fidelidadeEstornoService;

    public PagamentoService(PagamentoRepository pagamentoRepository, PedidoRepository pedidoRepository,
                            @Value("${stripe.secret-key:}") String stripeSecretKey,
                            @Value("${stripe.webhook-secret:}") String stripeWebhookSecret,
                            @Value("${stripe.checkout.success-url}") String checkoutSuccessUrl,
                            @Value("${stripe.checkout.cancel-url}") String checkoutCancelUrl,
                            ApplicationEventPublisher eventPublisher, EstoqueService estoqueService,
                            FidelidadeEstornoService fidelidadeEstornoService) {
        this.pagamentoRepository = pagamentoRepository;
        this.pedidoRepository = pedidoRepository;
        this.stripeSecretKey = stripeSecretKey;
        this.stripeWebhookSecret = stripeWebhookSecret;
        this.checkoutSuccessUrl = checkoutSuccessUrl;
        this.checkoutCancelUrl = checkoutCancelUrl;
        this.eventPublisher = eventPublisher;
        this.estoqueService = estoqueService;
        this.fidelidadeEstornoService = fidelidadeEstornoService;
    }

    @Transactional
    public CheckoutSessionResponse createCheckoutSession(Long pedidoId) {
        requireConfigured(stripeSecretKey, "STRIPE_SECRET_KEY");
        Pedido pedido = pedidoRepository.findById(pedidoId)
                .orElseThrow(() -> new PedidoNotFoundException("Pedido nao encontrado com id: " + pedidoId));

        if (pedido.getStatus() != StatusPedido.CRIADO
                && pedido.getStatus() != StatusPedido.AGUARDANDO_PAGAMENTO) {
            throw new IllegalStateException("O pedido nao pode iniciar um novo checkout no status atual");
        }

        List<ItemPedido> items = pedidoRepository.findItemsByPedidoId(pedidoId);
        if (items.isEmpty()) throw new IllegalArgumentException("Pedido nao possui itens para pagamento");
        if (pedido.getSubtotal() == null || pedido.getValorTotal() == null || pedido.getValorTotal().signum() == 0) {
            throw new IllegalStateException("Pedido ainda nao possui valor total congelado");
        }

        Pagamento pagamentoPendente = pagamentoRepository
                .findFirstByPedidoIdAndStatusOrderByDataHoraAtualizacaoDesc(pedidoId, "PENDENTE")
                .orElse(null);
        if (pagamentoPendente != null && pagamentoPendente.getReferencialExterna() != null) {
            try {
                Session existente = Session.retrieve(pagamentoPendente.getReferencialExterna(),
                        RequestOptions.builder().setApiKey(stripeSecretKey).build());
                if (!"expired".equalsIgnoreCase(existente.getStatus()) && existente.getUrl() != null) {
                    return new CheckoutSessionResponse(existente.getId(), existente.getUrl());
                }
            } catch (StripeException exception) {
                log.warn("Nao foi possivel reutilizar a sessao Stripe existente para o pedido {}: {}",
                        pedidoId, stripeFailureMessage(exception));
            }
        }

        long amountInCents = pedido.getValorTotal().setScale(2, RoundingMode.HALF_UP)
                .movePointRight(2).longValueExact();
        if (amountInCents <= 0) throw new IllegalArgumentException("Pedido possui total invalido");

        SessionCreateParams params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setClientReferenceId(pedido.getId().toString())
                .setSuccessUrl(successUrlWithSessionId())
                .setCancelUrl(checkoutCancelUrl)
                .putMetadata("pedido_id", pedido.getId().toString())
                .addLineItem(SessionCreateParams.LineItem.builder()
                        .setQuantity(1L)
                        .setPriceData(SessionCreateParams.LineItem.PriceData.builder()
                                .setCurrency("brl")
                                .setUnitAmount(amountInCents)
                                .setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
                                        .setName("Pedido " + pedidoId)
                                        .build())
                                .build())
                        .build())
                .build();

        try {
            Session session = Session.create(params, RequestOptions.builder()
                    .setApiKey(stripeSecretKey)
                    .setIdempotencyKey("pedido-" + pedidoId + "-checkout-" + UUID.randomUUID())
                    .build());

            Pagamento pagamento = pagamentoRepository.findByReferencialExterna(session.getId())
                    .orElseGet(Pagamento::new);
            pagamento.setPedidoId(pedidoId);
            pagamento.setStatus("PENDENTE");
            pagamento.setGetwayExterno("STRIPE");
            pagamento.setReferencialExterna(session.getId());
            pagamento.setStripePaymentIntentId(session.getPaymentIntent());
            pagamento.setMotivoFalha(null);
            pagamento.setDataHoraAtualizacao(new Date());
            pagamentoRepository.save(pagamento);

            if (pedido.getStatus() == StatusPedido.CRIADO) {
                eventPublisher.publishEvent(new PedidoAguardandoPagamentoEvent(pedidoId));
            }
            return new CheckoutSessionResponse(session.getId(), session.getUrl());
        } catch (StripeException | ArithmeticException exception) {
            registrarFalhaCriacaoCheckout(pedidoId, exception);
            if (exception instanceof ArithmeticException) {
                throw new IllegalStateException("Valor do pedido excede o limite suportado pelo Stripe", exception);
            }
            throw new IllegalStateException("Nao foi possivel criar a sessao de pagamento Stripe: "
                    + stripeFailureMessage((StripeException) exception), exception);
        }
    }

    @Transactional
    public void handleWebhook(String payload, String signature) {
        requireConfigured(stripeWebhookSecret, "STRIPE_WEBHOOK_SECRET");

        final Event event;
        try {
            event = Webhook.constructEvent(payload, signature, stripeWebhookSecret);
        } catch (Exception exception) {
            log.warn("Webhook Stripe rejeitado: assinatura ou payload invalido");
            throw new IllegalArgumentException("Assinatura do webhook Stripe invalida", exception);
        }

        log.info("Webhook Stripe recebido: id={}, tipo={}", event.getId(), event.getType());
        switch (event.getType()) {
            case "checkout.session.completed", "checkout.session.async_payment_succeeded",
                 "checkout.session.async_payment_failed", "checkout.session.expired" ->
                    processarEventoSessao(event);
            case "payment_intent.payment_failed" -> processarFalhaPaymentIntent(event);
            case "charge.refunded" -> processarReembolso(event);
            default -> log.debug("Evento Stripe ignorado: {}", event.getType());
        }
    }

    private void processarEventoSessao(Event event) {
        Session session = desserializar(event, Session.class);
        Long pedidoId = pedidoIdDaSessao(session);
        if (pedidoId == null) {
            log.error("Evento Stripe {} sem pedido_id: {}", event.getId(), event.getType());
            return;
        }

        Pagamento pagamento = pagamentoRepository.findByReferencialExterna(session.getId())
                .orElseGet(() -> criarPagamentoDoWebhook(session, pedidoId));
        if (event.getId() != null && event.getId().equals(pagamento.getUltimoEventoStripe())) return;

        pagamento.setStripePaymentIntentId(session.getPaymentIntent());
        String tipo = event.getType();
        if ("checkout.session.expired".equals(tipo)) {
            marcarFalhaDefinitiva(pagamento, "EXPIRADO", "Sessao Checkout expirada", event.getId());
            cancelarPedidoSeAguardando(pedidoId, "Sessao de pagamento Stripe expirada");
        } else if ("checkout.session.async_payment_failed".equals(tipo)) {
            marcarFalhaDefinitiva(pagamento, "FALHO", "Pagamento assincrono recusado pelo Stripe", event.getId());
            cancelarPedidoSeAguardando(pedidoId, "Pagamento Stripe recusado");
        } else if ("checkout.session.completed".equals(tipo)
                || "checkout.session.async_payment_succeeded".equals(tipo)) {
            if ("paid".equalsIgnoreCase(session.getPaymentStatus())) {
                marcarAprovado(pagamento, event.getId());
                confirmarPedido(pedidoId);
            } else if (!"APROVADO".equals(pagamento.getStatus())
                    && !"ESTORNADO".equals(pagamento.getStatus())) {
                pagamento.setStatus("PENDENTE");
                pagamento.setUltimoEventoStripe(event.getId());
                pagamento.setMotivoFalha(null);
                pagamento.setDataHoraAtualizacao(new Date());
                pagamentoRepository.save(pagamento);
                auditar("PAGAMENTO_PENDENTE", "Pagamento",
                        "pedidoId=" + pedidoId + ", referenciaExterna=" + session.getId());
            }
        }
    }

    private void processarFalhaPaymentIntent(Event event) {
        PaymentIntent intent = desserializar(event, PaymentIntent.class);
        Pagamento pagamento = pagamentoRepository.findByStripePaymentIntentId(intent.getId()).orElse(null);
        if (pagamento == null) {
            log.warn("Falha de PaymentIntent sem pagamento local: {}", intent.getId());
            return;
        }
        if (event.getId() != null && event.getId().equals(pagamento.getUltimoEventoStripe())) return;
        marcarFalhaDefinitiva(pagamento, "FALHO", "PaymentIntent recusado pelo Stripe", event.getId());
        cancelarPedidoSeAguardando(pagamento.getPedidoId(), "PaymentIntent Stripe recusado");
    }

    private void processarReembolso(Event event) {
        Charge charge = desserializar(event, Charge.class);
        String paymentIntentId = charge.getPaymentIntent();
        Pagamento pagamento = pagamentoRepository.findByStripePaymentIntentId(paymentIntentId).orElse(null);
        if (pagamento == null) {
            log.warn("Reembolso sem pagamento local: paymentIntent={}", paymentIntentId);
            return;
        }
        if (event.getId() != null && event.getId().equals(pagamento.getUltimoEventoStripe())) return;
        pagamento.setStatus("ESTORNADO");
        pagamento.setUltimoEventoStripe(event.getId());
        pagamento.setMotivoFalha("Pagamento reembolsado no Stripe");
        pagamento.setDataHoraAtualizacao(new Date());
        pagamentoRepository.save(pagamento);
        auditar("PAGAMENTO_ESTORNADO", "Pagamento",
                "pagamentoId=" + pagamento.getId() + ", pedidoId=" + pagamento.getPedidoId());
    }

    private void marcarAprovado(Pagamento pagamento, String eventoId) {
        if ("APROVADO".equals(pagamento.getStatus()) || "ESTORNADO".equals(pagamento.getStatus())) return;
        pagamento.setStatus("APROVADO");
        pagamento.setUltimoEventoStripe(eventoId);
        pagamento.setMotivoFalha(null);
        pagamento.setDataHoraAtualizacao(new Date());
        pagamentoRepository.save(pagamento);
        auditar("PAGAMENTO_APROVADO", "Pagamento",
                "pagamentoId=" + pagamento.getId() + ", pedidoId=" + pagamento.getPedidoId()
                        + ", gateway=STRIPE, referenciaExterna=" + pagamento.getReferencialExterna());
    }

    private void marcarFalhaDefinitiva(Pagamento pagamento, String status, String motivo, String eventoId) {
        if ("APROVADO".equals(pagamento.getStatus()) || "ESTORNADO".equals(pagamento.getStatus())) return;
        pagamento.setStatus(status);
        pagamento.setUltimoEventoStripe(eventoId);
        pagamento.setMotivoFalha(limitar(motivo, 1000));
        pagamento.setDataHoraAtualizacao(new Date());
        pagamentoRepository.save(pagamento);
        auditar("PAGAMENTO_FALHO", "Pagamento",
                "pagamentoId=" + pagamento.getId() + ", pedidoId=" + pagamento.getPedidoId() + ", motivo=" + motivo);
    }

    private void estornarPedido(Long pedidoId) {
        pedidoRepository.findById(pedidoId).ifPresent(pedido -> {
            if (pedido.getStatus() == StatusPedido.CONFIRMADO
                    || pedido.getStatus() == StatusPedido.EM_PREPARO
                    || pedido.getStatus() == StatusPedido.PRONTO
                    || pedido.getStatus() == StatusPedido.ENTREGUE) {
                eventPublisher.publishEvent(new com.uninter.raiazesdonordeste.pedido.domain.events.PedidoEstornadoEvent(
                        pedidoId, "Pagamento reembolsado no Stripe", "STRIPE"));
            }
        });
    }

    private void confirmarPedido(Long pedidoId) {
        pedidoRepository.findById(pedidoId).ifPresent(pedido -> {
            if (pedido.getStatus() == StatusPedido.AGUARDANDO_PAGAMENTO) {
                eventPublisher.publishEvent(new PedidoConfirmadoEvent(pedidoId, "STRIPE"));
            }
        });
    }

    private void cancelarPedidoSeAguardando(Long pedidoId, String motivo) {
        pedidoRepository.findById(pedidoId).ifPresent(pedido -> {
            if (pedido.getStatus() == StatusPedido.AGUARDANDO_PAGAMENTO) {
                eventPublisher.publishEvent(new PedidoCanceladoEvent(pedidoId, motivo, "STRIPE"));
            }
        });
    }

    private Pagamento criarPagamentoDoWebhook(Session session, Long pedidoId) {
        Pagamento pagamento = new Pagamento();
        pagamento.setPedidoId(pedidoId);
        pagamento.setGetwayExterno("STRIPE");
        pagamento.setReferencialExterna(session.getId());
        pagamento.setStripePaymentIntentId(session.getPaymentIntent());
        pagamento.setStatus("PENDENTE");
        pagamento.setDataHoraAtualizacao(new Date());
        return pagamentoRepository.save(pagamento);
    }

    private <T extends StripeObject> T desserializar(Event event, Class<T> tipo) {
        return event.getDataObjectDeserializer().getObject()
                .map(tipo::cast)
                .orElseGet(() -> tipo.cast(event.getDataObjectDeserializer().deserializeUnsafe()));
    }

    private Long pedidoIdDaSessao(Session session) {
        Map<String, String> metadata = session.getMetadata();
        String pedidoId = metadata == null ? null : metadata.get("pedido_id");
        if (pedidoId == null || pedidoId.isBlank()) pedidoId = session.getClientReferenceId();
        if (pedidoId == null || pedidoId.isBlank()) return null;
        try {
            return Long.valueOf(pedidoId);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private void registrarFalhaCriacaoCheckout(Long pedidoId, Exception exception) {
        Pagamento pagamento = new Pagamento();
        pagamento.setPedidoId(pedidoId);
        pagamento.setStatus("FALHO");
        pagamento.setGetwayExterno("STRIPE");
        pagamento.setMotivoFalha(limitar(exception.getClass().getSimpleName() + ": " + exception.getMessage(), 1000));
        pagamento.setDataHoraAtualizacao(new Date());
        pagamentoRepository.save(pagamento);
        auditar("PAGAMENTO_FALHO", "Pagamento",
                "pedidoId=" + pedidoId + ", fase=CRIACAO_CHECKOUT, tipo=" + exception.getClass().getSimpleName());
    }

    private String stripeFailureMessage(StripeException exception) {
        String message = exception.getMessage();
        return limitar(message == null || message.isBlank() ? exception.getClass().getSimpleName() : message, 300);
    }

    private String limitar(String valor, int tamanho) {
        if (valor == null) return null;
        return valor.length() <= tamanho ? valor : valor.substring(0, tamanho);
    }

    private void auditar(String acao, String entidade, String detalhes) {
        eventPublisher.publishEvent(new AuditoriaEvent(acao, entidade, detalhes, null));
    }

    private void requireConfigured(String value, String variableName) {
        if (value == null || value.isBlank()) throw new IllegalStateException(variableName + " nao configurada");
    }

    private String successUrlWithSessionId() {
        if (checkoutSuccessUrl.contains("{CHECKOUT_SESSION_ID}")) return checkoutSuccessUrl;
        return checkoutSuccessUrl + (checkoutSuccessUrl.contains("?") ? "&" : "?")
                + "session_id={CHECKOUT_SESSION_ID}";
    }
}
