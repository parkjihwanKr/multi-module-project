package com.memecommerce.order.infra.ddb.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.infra.ddb.repository.OrderLineDdbAdapterV1;
import com.memecommerce.order.port.service.OrderLinePersistenceServiceV1;
import java.time.Instant;
import java.util.List;
import com.memecommerce.common.contract.transaction.AtomicWrite;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OrderLineServiceImplV1 implements OrderLinePersistenceServiceV1 {
  private final OrderLineDdbAdapterV1 adapter;

  @Override
  public Optional<Order> get(String id) {
    return adapter.get(id);
  }

  @Override
  public Order prepare(Order order, List<AtomicWrite> writes) {
    return adapter.prepare(order, writes);
  }

  @Override
  public Order prepareBurst(Order order, int maxOrdersPerBuyer, List<AtomicWrite> writes) {
    return adapter.prepareBurst(order, maxOrdersPerBuyer, writes);
  }

  @Override
  public void claimPayment(
      String id, String sub, String key, String paymentKey,
      String provider, String currency, Instant now) {
    adapter.claimPayment(id, sub, key, paymentKey, provider, currency, now);
  }

  @Override
  public void failed(String id, String key, Instant now, List<AtomicWrite> writes) {
    adapter.failed(id, key, now, writes);
  }

  @Override
  public void expire(String id, Instant now, List<AtomicWrite> writes) {
    adapter.expire(id, now, writes);
  }

  @Override
  public void paid(String id, String key, Instant now, List<AtomicWrite> writes) {
    adapter.paid(id, key, now, writes);
  }

  @Override
  public Order cancel(String id, Instant now, List<AtomicWrite> writes) {
    return adapter.cancel(id, now, writes);
  }

  @Override
  public void refunded(String id, String key, Instant now, List<AtomicWrite> writes) {
    adapter.refunded(id, key, now, writes);
  }
}
