package com.memecommerce.payment.app;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.usecase.snapshot.InventorySnapshot;
import com.memecommerce.order.port.export.OrderCommandOutboundPortV1;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.order.port.snapshot.OrderSnapshot;
import com.memecommerce.payment.domain.exception.PaymentCustomException;
import com.memecommerce.payment.port.app.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentOutboxProcessorServiceV1;
import com.memecommerce.payment.port.usecase.outbox.ConsumePaymentOutboxCommand;
import com.memecommerce.payment.port.usecase.outbox.PublishPaymentOutboxToQueueCommand;
import com.memecommerce.payment.port.usecase.sqs.event.ConsumePaymentOutboxEvent;
import com.memecommerce.payment.port.usecase.sqs.event.EventType;
import com.memecommerce.product.port.export.ProductCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import java.time.Duration;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentOutboxConsumeApplicationServiceImplV1
    implements PaymentEventApplicationServiceV1 {
  private static final String ORDER_STATUS_PAID = "PAID";

  private final PaymentCommandServiceV1 paymentCommandService;
  private final PaymentOutboxProcessorServiceV1 paymentOutboxProcessorService;
  private final ProductCommandOutboundPortV1 productCommandOutboundPort;
  private final OrderCommandOutboundPortV1 orderCommandOutboundPort;
  private final OrderQueryOutboundPortV1 orderQueryOutboundPort;
  private final InventoryCommandOutboundPortV1 inventoryCommandOutboundPort;
  private final InventoryReservationCommandOutboundPortV1 inventoryReservationCommandOutboundPort;

  @Override
  public void publishToQueue(PublishPaymentOutboxToQueueCommand cmd) {
    if (cmd.getOutboxIds() == null || cmd.getOutboxIds().isEmpty()) return;

    for (String outboxId : cmd.getOutboxIds())
      paymentOutboxProcessorService.publishOneToQueue(outboxId);
  }

  @Override
  public void consume(ConsumePaymentOutboxCommand cmd) {
    for (ConsumePaymentOutboxEvent event : cmd.getEvents()) consumeOne(event);
  }

  private void consumeOne(ConsumePaymentOutboxEvent event) {
    EventType eventType = EventType.from(event.getEventType());
    if (eventType != EventType.PAYMENT_CONFIRMED) return;

    String outboxId = event.getOutboxId();
    String paymentId = event.getPaymentId();
    String orderId = event.getOrderId();

    boolean claimed = paymentOutboxProcessorService.claimForConsume(outboxId);
    if (!claimed) return;

    try {
      OrderSnapshot currentOrder = orderQueryOutboundPort.getById(orderId);
      String idempotencyKey = currentOrder.getIdempotencyKey();
      String productId = currentOrder.getProductId();
      Long productQty = currentOrder.getProductQty();


      boolean orderAlreadyPaid = ORDER_STATUS_PAID.equals(currentOrder.getStatus());
      if (!orderAlreadyPaid) {
        inventoryReservationCommandOutboundPort.release(
            // prevOrderId와 orderId는 같음
            HoldInventoryReservationCommand.of(
                orderId,
                orderId,
                productId,
                productQty,
                Duration.ofMinutes(10),
                null,
                idempotencyKey));

        InventorySnapshot inventorySnapshot =
            inventoryCommandOutboundPort.consume(productId, productQty);

        if (inventorySnapshot.getAvailableQty() == 0L) {
          productCommandOutboundPort.updateSoldOut(inventorySnapshot.getProductId());
        }

        OrderSnapshot paidOrder = orderCommandOutboundPort.markPaid(orderId);
        ValidationAssert.requireTrue(
            ORDER_STATUS_PAID.equals(paidOrder.getStatus()),
            "order status must be PAID");
      }

      paymentCommandService.confirmAsync(paymentId, outboxId);
      paymentOutboxProcessorService.markDone(outboxId);

    } catch (PaymentCustomException | IllegalArgumentException | IllegalStateException e) {
      paymentOutboxProcessorService.requeue(outboxId);
      throw e;
    } catch (RuntimeException e) {
      paymentOutboxProcessorService.markFailed(outboxId);
      throw e;
    }
  }
}
