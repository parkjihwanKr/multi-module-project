package com.memecommerce.payment.port.repository;

import com.memecommerce.payment.domain.entity.Payment;
import java.time.Instant;

public interface PaymentAtomicRepositoryV1 {
  Payment markRefunding(String orderId, Long expectedVer, Instant now, String updatedIntentKey);
}
