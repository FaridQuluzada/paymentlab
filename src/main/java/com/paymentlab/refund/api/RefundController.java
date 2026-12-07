package com.paymentlab.refund.api;

import com.paymentlab.refund.application.RefundService;
import com.paymentlab.refund.domain.Refund;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments/{paymentId}/refunds")
@Tag(name = "Refunds")
public class RefundController {

    private final RefundService refundService;

    public RefundController(RefundService refundService) {
        this.refundService = refundService;
    }

    @PostMapping
    @Operation(summary = "Refund a captured payment fully or partially")
    public ResponseEntity<RefundResponse> refund(@PathVariable UUID paymentId,
            @Valid @RequestBody(required = false) CreateRefundRequest request) {
        CreateRefundRequest effective = request == null ? new CreateRefundRequest(null, null) : request;
        Refund refund = refundService.refund(paymentId, effective.amount(), effective.reason());
        return ResponseEntity.status(HttpStatus.CREATED).body(RefundResponse.from(refund));
    }

    @GetMapping
    @Operation(summary = "List refunds of a payment, oldest first")
    public List<RefundResponse> history(@PathVariable UUID paymentId) {
        return refundService.history(paymentId).stream().map(RefundResponse::from).toList();
    }
}
