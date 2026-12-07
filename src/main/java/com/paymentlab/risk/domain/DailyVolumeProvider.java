package com.paymentlab.risk.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public interface DailyVolumeProvider {

    BigDecimal volumeSince(UUID merchantId, String currency, Instant from);
}
