package com.paymentlab.payment.application;

import com.paymentlab.payment.domain.PaymentRepository;
import com.paymentlab.payment.domain.PaymentStatus;
import com.paymentlab.risk.domain.DailyVolumeProvider;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class PaymentDailyVolumeAdapter implements DailyVolumeProvider {

    private final PaymentRepository paymentRepository;

    public PaymentDailyVolumeAdapter(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Override
    public BigDecimal volumeSince(UUID merchantId, String currency, Instant from) {
        return paymentRepository.sumAmountSince(merchantId, currency, from,
                PaymentStatus.countedTowardsDailyVolume());
    }
}
