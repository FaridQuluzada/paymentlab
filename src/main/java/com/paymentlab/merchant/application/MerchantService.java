package com.paymentlab.merchant.application;

import com.paymentlab.common.error.DuplicateResourceException;
import com.paymentlab.common.error.ErrorCode;
import com.paymentlab.common.error.ResourceNotFoundException;
import com.paymentlab.merchant.domain.Merchant;
import com.paymentlab.merchant.domain.MerchantLimits;
import com.paymentlab.merchant.domain.MerchantRepository;
import com.paymentlab.merchant.domain.MerchantRules;
import com.paymentlab.merchant.domain.MerchantStatus;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MerchantService {

    private static final Logger log = LoggerFactory.getLogger(MerchantService.class);

    private final MerchantRepository merchantRepository;
    private final Clock clock;

    public MerchantService(MerchantRepository merchantRepository, Clock clock) {
        this.merchantRepository = merchantRepository;
        this.clock = clock;
    }

    @Transactional
    public Merchant register(String name, Set<String> supportedCurrencies, MerchantLimits limits,
            MerchantRules rules) {
        String trimmedName = name.strip();
        if (merchantRepository.existsByNameIgnoreCase(trimmedName)) {
            throw new DuplicateResourceException(ErrorCode.MERCHANT_ALREADY_EXISTS,
                    "A merchant named '" + trimmedName + "' already exists");
        }
        Merchant merchant = merchantRepository.save(
                Merchant.register(trimmedName, supportedCurrencies, limits, rules, clock.instant()));
        log.info("Merchant registered: merchantId={} currencies={}", merchant.getId(),
                merchant.getSupportedCurrencies());
        return merchant;
    }

    @Transactional(readOnly = true)
    public Merchant get(UUID merchantId) {
        return merchantRepository.findById(merchantId)
                .orElseThrow(() -> new ResourceNotFoundException("Merchant", merchantId));
    }

    @Transactional(readOnly = true)
    public List<Merchant> list() {
        return merchantRepository.findAll(Sort.by("name"));
    }

    @Transactional
    public Merchant changeStatus(UUID merchantId, MerchantStatus status) {
        Merchant merchant = get(merchantId);
        if (merchant.getStatus() != status) {
            merchant.changeStatus(status, clock.instant());
            log.info("Merchant status changed: merchantId={} status={}", merchantId, status);
        }
        return merchant;
    }
}
