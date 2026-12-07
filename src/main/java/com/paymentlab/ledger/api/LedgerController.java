package com.paymentlab.ledger.api;

import com.paymentlab.ledger.application.LedgerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments/{paymentId}/ledger")
@Tag(name = "Ledger")
public class LedgerController {

    private final LedgerService ledgerService;

    public LedgerController(LedgerService ledgerService) {
        this.ledgerService = ledgerService;
    }

    @GetMapping
    @Operation(summary = "List ledger entries recorded for a payment")
    public List<LedgerEntryResponse> list(@PathVariable UUID paymentId) {
        return ledgerService.findByPayment(paymentId).stream().map(LedgerEntryResponse::from).toList();
    }
}
