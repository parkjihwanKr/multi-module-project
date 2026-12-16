package com.memecommerce.order.port.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.common.contract.transaction.AtomicWrite;
import java.util.List;
import java.time.Instant;
import java.util.Optional;

public interface OrderLinePersistenceServiceV1 {
  Optional<Order> get(String id);
  Order prepare(Order order, List<AtomicWrite> writes);
  Order prepareBurst(Order order, int maxOrdersPerBuyer, List<AtomicWrite> writes);
  void claimPayment(String id, String sub, String key, String paymentKey,
      String provider, String currency, Instant now);
  void failed(String id, String key, Instant now, List<AtomicWrite> writes);
  void expire(String id, Instant now, List<AtomicWrite> writes);
  void paid(String id, String key, Instant now, List<AtomicWrite> writes);
  Order cancel(String id, Instant now, List<AtomicWrite> writes);
  void refunded(String id, String key, Instant now, List<AtomicWrite> writes);
}
