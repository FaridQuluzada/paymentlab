package com.paymentlab.merchant.api;

import com.paymentlab.common.money.MonetaryAmounts;
import com.paymentlab.merchant.application.MerchantService;
import com.paymentlab.merchant.domain.Merchant;
import com.paymentlab.merchant.domain.MerchantLimits;
import com.paymentlab.merchant.domain.MerchantRules;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/merchants")
@Tag(name = "Merchants")
public class MerchantController {

    private final MerchantService merchantService;

    public MerchantController(MerchantService merchantService) {
        this.merchantService = merchantService;
    }

    @PostMapping
    @Operation(summary = "Register a merchant")
    public ResponseEntity<MerchantResponse> register(@Valid @RequestBody RegisterMerchantRequest request) {
        MerchantLimits limits = new MerchantLimits(
                MonetaryAmounts.normalize(request.perTransactionLimit()),
                MonetaryAmounts.normalize(request.dailyLimit()),
                MonetaryAmounts.normalize(request.minTransactionAmount()));
        MerchantRules rules = new MerchantRules(request.descriptionRequired(), request.partialRefundsAllowed(),
                request.highValueAllowed());
        Merchant merchant = merchantService.register(request.name(), request.supportedCurrencies(), limits, rules);
        return ResponseEntity.created(URI.create("/api/merchants/" + merchant.getId()))
                .body(MerchantResponse.from(merchant));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a merchant by id")
    public MerchantResponse get(@PathVariable UUID id) {
        return MerchantResponse.from(merchantService.get(id));
    }

    @GetMapping
    @Operation(summary = "List merchants")
    public List<MerchantResponse> list() {
        return merchantService.list().stream().map(MerchantResponse::from).toList();
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activate or deactivate a merchant")
    public MerchantResponse changeStatus(@PathVariable UUID id,
            @Valid @RequestBody UpdateMerchantStatusRequest request) {
        return MerchantResponse.from(merchantService.changeStatus(id, request.status()));
    }
}
