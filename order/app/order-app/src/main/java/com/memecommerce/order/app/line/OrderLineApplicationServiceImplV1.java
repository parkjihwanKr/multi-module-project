package com.memecommerce.order.app.line;

import com.memecommerce.common.contract.transaction.AtomicWrite;
import com.memecommerce.inventory.port.export.service.InventoryOrderTxnOutboundPortV1;
import com.memecommerce.inventory.port.export.usecase.command.InventoryOrderTxnCommand;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.port.service.OrderLinePersistenceServiceV1;
import com.memecommerce.order.port.service.OrderLineServiceV1;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

/** 주문과 외부 재고 변경의 원자적 실행 계획을 app에서 조율한다. */
@RequiredArgsConstructor
public final class OrderLineApplicationServiceImplV1 implements OrderLineServiceV1 {
  private final OrderLinePersistenceServiceV1 service;
  private final InventoryOrderTxnOutboundPortV1 inventory;

  public Optional<Order> get(String id) { return service.get(id); }
  public Order prepare(Order order) { return service.prepare(order, plan(order, "RESERVE", order.getCreatedAt())); }
  public Order prepareBurst(Order order, int maxOrdersPerBuyer) {
    return service.prepareBurst(order, maxOrdersPerBuyer, plan(order, "RESERVE", order.getCreatedAt()));
  }
  public void claimPayment(String id, String sub, String key, String paymentKey,
      String provider, String currency, Instant now) {
    service.claimPayment(id, sub, key, paymentKey, provider, currency, now);
  }
  public void failed(String id, String key, Instant now) {
    service.failed(id, key, now, plan(id, "RELEASE", OrderStatus.CANCELLED, now));
  }
  public void expire(String id, Instant now) {
    service.expire(id, now, plan(id, "RELEASE", OrderStatus.CANCELLED, now));
  }
  public void paid(String id, String key, Instant now) {
    service.paid(id, key, now, plan(id, "CONSUME", OrderStatus.PAID, now));
  }
  public Order cancel(String id, Instant now) {
    return service.cancel(id, now, plan(id, "RELEASE", OrderStatus.CANCELLED, now));
  }
  public void refunded(String id, String key, Instant now) {
    service.refunded(id, key, now, plan(id, "REFUND", OrderStatus.REFUNDED, now));
  }

  private List<AtomicWrite> plan(String id, String action, OrderStatus terminal, Instant now) {
    return get(id).filter(order -> order.getStatus() != terminal)
        .map(order -> plan(order, action, now)).orElse(List.of());
  }
  private List<AtomicWrite> plan(Order order, String action, Instant now) {
    return order.getLines().stream().filter(line -> line.getTargetType() == OrderType.PRODUCT)
        .flatMap(line -> inventory.plan(new InventoryOrderTxnCommand(line.getInventoryId(),
            line.getQuantity(), action, order.getStorageScope(), order.getCampaignId(), now)).stream()).toList();
  }
}
