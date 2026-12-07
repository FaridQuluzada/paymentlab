package com.paymentlab.notification.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRecordRepository extends JpaRepository<NotificationRecord, UUID> {

    List<NotificationRecord> findByPaymentIdOrderByEventTimestampAscRecordedAtAsc(UUID paymentId);
}
