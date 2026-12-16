package com.memecommerce.order.app.burst.prepare;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.memecommerce.inventory.port.export.service.InventoryOrderTxnOutboundPortV1;
import com.memecommerce.order.app.burst.prepare.policy.BurstPrepareProductOrderPolicy;
import com.memecommerce.order.contract.queue.ProductOrderQueuePort;
import com.memecommerce.order.contract.queue.QueuedProductOrder;
import com.memecommerce.order.contract.queue.QueuedProductOrderStatus;
import com.memecommerce.order.contract.usecase.request.ConsumeProductOrderRequest;
import com.memecommerce.order.contract.usecase.request.PrepareOrderLineRequest;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.port.burst.prepare.BurstPrepareProductOrderServiceV1;
import com.memecommerce.order.port.service.prepare.ProductOrderMessageServiceV1;
import com.memecommerce.order.port.usecase.command.PrepareOrderLinesCommand;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.export.snapshot.BurstProductSalesSnapshot;
import com.memecommerce.product.port.export.snapshot.ProductSalesSnapshot;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BurstAcceptedBeforeDeadlineTest {
  @Test void acceptedOrderCanReserveAfterSaleEndsWithoutReopeningAdmissions() {
    Instant end = Instant.parse("2026-11-04T08:15:00Z");
    var queue = mock(ProductOrderQueuePort.class);
    var store = mock(BurstPrepareProductOrderServiceV1.class);
    var products = mock(ProductQueryOutboundPortV1.class);
    var messages = mock(ProductOrderMessageServiceV1.class);
    var policy = mock(BurstPrepareProductOrderPolicy.class);
    var inventory = mock(InventoryOrderTxnOutboundPortV1.class);
    var input = mock(PrepareOrderLineRequest.class);
    var item = mock(PrepareOrderLineRequest.Item.class);
    when(item.getTargetType()).thenReturn("PRODUCT");
    when(item.getTargetId()).thenReturn("product");
    when(item.getInventoryId()).thenReturn("product");
    when(item.getQuantity()).thenReturn(1L);
    when(input.getItems()).thenReturn(List.of(item));
    when(input.getIdempotencyKey()).thenReturn("request");
    when(input.getOrderedSub()).thenReturn("buyer");
    when(policy.lineOrderId(input)).thenReturn("order");
    when(policy.planLineCommand(any(), any(), any(), any(), any())).thenReturn(mock(PrepareOrderLinesCommand.class));
    var message = new QueuedProductOrder("request", "buyer", "product", "{}", end.minusSeconds(1).toEpochMilli(), "sale");
    when(messages.readMessage("message")).thenReturn(message);
    when(messages.toRequest(message)).thenReturn(input);
    when(queue.getStatus("request", "buyer")).thenReturn(Optional.of(new QueuedProductOrderStatus("request", "QUEUED", null, null)));
    when(products.getBurstSalesSnapshot("product")).thenReturn(new BurstProductSalesSnapshot(
        ProductSalesSnapshot.builder().id("product").ownerSub("seller").name("상품").price(BigDecimal.TEN)
            .status("ON_SALE").saleStartAt(end.minusSeconds(2700)).saleEndAt(end).build(), "sale"));
    when(store.get("order")).thenReturn(Optional.empty());
    var saved = mock(Order.class);
    when(saved.getId()).thenReturn("order");
    when(saved.getTotalPrice()).thenReturn(BigDecimal.TEN);
    when(saved.getStatus()).thenReturn(OrderStatus.PAYMENT_PENDING);
    when(saved.getLines()).thenReturn(List.of());
    when(store.prepare(any())).thenReturn(saved);
    var app = new BurstPrepareProductOrderApplicationServiceImplV1(queue, store, products,
        mock(UserQueryOutboundPortV1.class), policy, Clock.fixed(end.plusSeconds(30), ZoneOffset.UTC), 2, 2, messages, inventory);
    assertDoesNotThrow(() -> app.consume(ConsumeProductOrderRequest.of("message", 1)));
    verify(queue).succeeded("request", "buyer", "order");
    verify(store, never()).validateCampaign(anyString());
    clearInvocations(products);
    assertDoesNotThrow(() -> app.enqueue(input));
    verifyNoInteractions(products);
    verify(queue).enqueue(any());
    when(queue.getStatus("request", "buyer")).thenReturn(Optional.empty());
    assertThrows(RuntimeException.class, () -> app.enqueue(input));
    verify(queue, times(1)).enqueue(any());
  }
}
