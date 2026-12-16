package com.memecommerce.order.port.service;

import com.memecommerce.order.domain.entity.Order;
import java.time.Instant;
import java.util.Optional;

public interface OrderLineServiceV1 {
  Optional<Order> get(String id);
  Order prepare(Order order);
  Order prepareBurst(Order order, int maxOrdersPerBuyer);
  void claimPayment(String id, String sub, String key, String paymentKey,
      String provider, String currency, Instant now);
  void failed(String id, String key, Instant now);
  void expire(String id, Instant now);
  void paid(String id, String key, Instant now);
  Order cancel(String id, Instant now);
  void refunded(String id, String key, Instant now);
}
