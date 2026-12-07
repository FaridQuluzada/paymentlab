package com.paymentlab.merchant.domain;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MerchantRepository extends JpaRepository<Merchant, UUID> {

    boolean existsByNameIgnoreCase(String name);
}
