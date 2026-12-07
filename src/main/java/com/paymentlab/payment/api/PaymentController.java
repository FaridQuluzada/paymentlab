package com.paymentlab.payment.api;

import com.paymentlab.common.web.PageResponse;
import com.paymentlab.payment.application.PaymentService;
import com.paymentlab.payment.domain.Payment;
import com.paymentlab.payment.domain.PaymentStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
@Tag(name = "Payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    @Operation(summary = "Authorize a payment",
            description = "Creates a payment and returns it in status AUTHORIZED, or DECLINED when the simulated "
                    + "provider declines it.")
    public ResponseEntity<PaymentResponse> authorize(@Valid @RequestBody CreatePaymentRequest request) {
        Payment payment = paymentService.authorize(request.merchantId(), request.amount(), request.currency(),
                request.description());
        return ResponseEntity.created(URI.create("/api/payments/" + payment.getId()))
                .body(PaymentResponse.from(payment));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a payment by id")
    public PaymentResponse get(@PathVariable UUID id) {
        return PaymentResponse.from(paymentService.get(id));
    }

    @GetMapping
    @Operation(summary = "List payments, newest first")
    public PageResponse<PaymentResponse> list(
            @RequestParam(required = false) UUID merchantId,
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return PageResponse.from(paymentService.search(merchantId, status, page, size), PaymentResponse::from);
    }

    @PostMapping("/{id}/capture")
    @Operation(summary = "Capture an authorized payment")
    public PaymentResponse capture(@PathVariable UUID id) {
        return PaymentResponse.from(paymentService.capture(id));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel an authorized payment before capture")
    public PaymentResponse cancel(@PathVariable UUID id) {
        return PaymentResponse.from(paymentService.cancel(id));
    }
}
