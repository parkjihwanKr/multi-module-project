package com.memecommerce.payment.app;

import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.usecase.snapshot.InventorySnapshot;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.port.export.OrderCommandOutboundPortV1;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.order.port.snapshot.OrderSnapshot;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.port.service.PaymentOutboxProcessorServiceV1;
import com.memecommerce.payment.port.usecase.outbox.ConsumePaymentOutboxCommand;
import com.memecommerce.product.port.export.ProductCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.usecase.command.HoldInventoryReservationCommand;
import java.time.Duration;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PaymentOutboxConsumeApplicationServiceImplV1
    implements PaymentEventApplicationServiceV1 {
  private final PaymentCommandServiceV1 paymentCommandService;
  private final PaymentOutboxProcessorServiceV1 paymentOutboxProcessorService;
  private final ProductCommandOutboundPortV1 productCommandOutboundPort;
  private final OrderCommandOutboundPortV1 orderCommandOutboundPort;
  private final OrderQueryOutboundPortV1 orderQueryOutboundPort;
  private final InventoryCommandOutboundPortV1 inventoryCommandOutboundPort;
  private final InventoryReservationCommandOutboundPortV1 inventoryReservationCommandOutboundPort;

  @Override
  public void consume(ConsumePaymentOutboxCommand cmd) {
    if (cmd == null || cmd.getEvents() == null || cmd.getEvents().isEmpty()) {
      return;
    }

    for (var event : cmd.getEvents()) {
      String outboxId = event.getOutboxId();
      String orderId = event.getOrderId();
      String idempotencyKey = event.getIdempotencyKey();
      String productId = event.getProductId();
      Long productQty = event.getProductQty();

      boolean claimed = paymentOutboxProcessorService.claimForConsume(outboxId);
      if (!claimed) continue;

      boolean orderAlreadyPaid = false;

      try {
        OrderSnapshot currentOrder = orderQueryOutboundPort.findById(orderId);
        orderAlreadyPaid = OrderStatus.PAID.getCode().equals(currentOrder.getStatus());

        if (!orderAlreadyPaid) {
          inventoryReservationCommandOutboundPort.release(
              HoldInventoryReservationCommand.of(
                  null,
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
          orderAlreadyPaid = OrderStatus.PAID.getCode().equals(paidOrder.getStatus());
        }

        paymentCommandService.confirmAsync(orderId, outboxId);

      } catch (Exception e) {
        if (orderAlreadyPaid) {
          paymentOutboxProcessorService.requeue(outboxId);
        } else {
          paymentOutboxProcessorService.markFailed(outboxId);
        }
        throw e;
      }
    }
  }
}
