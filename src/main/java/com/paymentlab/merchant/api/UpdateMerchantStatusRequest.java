package com.paymentlab.merchant.api;

import com.paymentlab.merchant.domain.MerchantStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateMerchantStatusRequest(@NotNull MerchantStatus status) {
}
