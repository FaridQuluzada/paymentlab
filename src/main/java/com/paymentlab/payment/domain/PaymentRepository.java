package com.paymentlab.payment.domain;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<Payment, UUID>, JpaSpecificationExecutor<Payment> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.id = :id")
    Optional<Payment> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            select coalesce(sum(p.amount), 0)
            from Payment p
            where p.merchantId = :merchantId
              and p.currency = :currency
              and p.createdAt >= :from
              and p.status in :statuses
            """)
    BigDecimal sumAmountSince(@Param("merchantId") UUID merchantId, @Param("currency") String currency,
            @Param("from") Instant from, @Param("statuses") Collection<PaymentStatus> statuses);
}
