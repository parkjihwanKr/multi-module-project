package com.memecommerce.order.app;

import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.usecase.command.RestockInventoryCommand;
import com.memecommerce.inventory.port.usecase.snapshot.InventorySnapshot;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.app.OrderEventApplicationServiceV1;
import com.memecommerce.order.port.service.OrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.service.RefundOrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.usecase.outbox.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.order.port.usecase.outbox.reqeust.ConsumeOrderOutboxRequest;
import com.memecommerce.order.port.usecase.outbox.result.ConsumeOrderOutboxMessageResult;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.snapshot.PaymentSnapshot;
import com.memecommerce.payment.port.snapshot.RefundPaymentSnapshot;
import com.memecommerce.payment.port.usecase.command.RefundPaymentCommand;
import com.memecommerce.payment.port.usecase.query.GetPaymentQuery;
import com.memecommerce.payment.port.usecase.query.UpdatePaymentQuery;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.usecase.command.ConfirmInventoryReservationCommand;
import com.memecommerce.reservation.port.usecase.snapshot.InventoryReservationSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderEventApplicationServiceImplV1 implements OrderEventApplicationServiceV1 {
  private final OrderQueryServiceV1 orderQueryService;
  private final OrderOutboxProcessorServiceV1 orderOutboxProcessorService;
  private final RefundOrderOutboxProcessorServiceV1 refundOutboxProcessorService;
  private final InventoryReservationCommandOutboundPortV1 inventoryReservationCommandOutboundPort;
  private final InventoryCommandOutboundPortV1 inventoryCommandOutboundPort;
  private final PaymentQueryOutboundPortV1 paymentQueryOutboundPort;
  private final PaymentCommandOutboundPortV1 paymentCommandOutboundPort;

  @Override
  public void publishToQueue(PublishOrderOutboxToQueueCommand cmd) {
    // DynamoDB Stream에서 감지한 Order Outbox 이벤트를 실제 SQS 큐로 발행한다.
    orderOutboxProcessorService.publishToQueue(cmd);
  }

  @Override
  public void consume(ConsumeOrderOutboxRequest request) {
    // 일반 Order Outbox 메시지를 순회하며 후속 처리를 수행한다.
    for (var message : request.messages()) {
      // SQS 원문 메시지를 애플리케이션에서 다루기 쉬운 결과 객체로 변환한다.
      ConsumeOrderOutboxMessageResult messageResult =
          orderOutboxProcessorService.convertToMessageResult(message);

      final String outboxId = messageResult.getOutboxId();
      final String orderId = messageResult.getOrderId();
      final String productId = messageResult.getProductId();

      // 다른 Lambda 인스턴스나 재시도 메시지가 이미 처리 중이면 이번 메시지는 건너뛴다.
      if (!orderOutboxProcessorService.tryMarkProcessing(outboxId)) {
        continue;
      }

      // 주문은 환불 진행 상태여야 하며, 주문의 멱등키를 후속 처리의 기준 키로 사용한다.
      Order order = orderQueryService.getRefundingOrderById(orderId);
      final String refundIdemKey = order.getIdempotencyKey();

      // 결제 정보를 조회한 뒤 PG 환불 요청을 수행한다.
      RefundPaymentSnapshot refundPaymentSnapshot =
          paymentQueryOutboundPort.find(GetPaymentQuery.of(orderId, productId, null));
      PaymentSnapshot pgPaymentSnapshot =
          paymentCommandOutboundPort.refund(
              RefundPaymentCommand.from(
                  refundPaymentSnapshot, order.getCancelReason().getDisplay()));

      // 예약 재고를 확정하고 실제 재고를 소비 처리한다.
      final Long productQty = order.getQuantity();
      InventoryReservationSnapshot inventoryReservationSnapshot =
          inventoryReservationCommandOutboundPort.confirm(
              ConfirmInventoryReservationCommand.of(productId, orderId, productQty, refundIdemKey));

      InventorySnapshot inventorySnapshot =
          inventoryCommandOutboundPort.consume(productId, order.getQuantity());
    }
  }

  @Override
  public void consumeRefund(ConsumeOrderOutboxRequest request) {
    // 환불 전용 Outbox 메시지를 처리한다. 실패 시 outbox 상태를 남기고 예외를 다시 던져 SQS 재시도를 유도한다.
    for (var message : request.messages()) {
      // SQS 메시지 본문에서 outbox/order/product 식별자를 추출한다.
      ConsumeOrderOutboxMessageResult messageResult =
          refundOutboxProcessorService.convertToMessageResult(message);

      final String outboxId = messageResult.getOutboxId();
      final String orderId = messageResult.getOrderId();
      final String productId = messageResult.getProductId();

      // outbox 선점에 실패하면 이미 처리 중이거나 완료된 메시지로 보고 ACK 대상에 포함한다.
      if (!refundOutboxProcessorService.tryMarkProcessing(outboxId)) {
        continue;
      }

      try {
        // 환불 중인 주문만 후속 처리하며, 주문 멱등키를 payment/refund/restock 전체 기준으로 사용한다.
        Order order = orderQueryService.getRefundingOrderById(orderId);
        final String refundIdemKey = order.getIdempotencyKey();

        // PG 환불 전에 Payment 쪽 refund 상태 전처리를 보장한다.
        RefundPaymentSnapshot refundPaymentSnapshot =
            paymentQueryOutboundPort.find(GetPaymentQuery.of(orderId, productId, null));
        paymentQueryOutboundPort.updateRefund(
            UpdatePaymentQuery.of(
                orderId, productId, refundPaymentSnapshot.getPaymentKey(), refundIdemKey));
        refundPaymentSnapshot =
            paymentQueryOutboundPort.find(GetPaymentQuery.of(orderId, productId, null));

        // 전처리된 Payment 스냅샷을 기준으로 PG 환불을 호출한다.
        PaymentSnapshot pgPaymentSnapshot =
            paymentCommandOutboundPort.refund(
                RefundPaymentCommand.from(
                    refundPaymentSnapshot, order.getCancelReason().getDisplay()));

        // 환불 완료 후 판매 차감된 재고를 멱등키 기준으로 복구한다.
        InventorySnapshot inventorySnapshot =
            inventoryCommandOutboundPort.restock(
                RestockInventoryCommand.of(productId, order.getQuantity(), refundIdemKey));

        // 모든 후속 처리가 끝난 뒤 Order REFUNDED 전환과 Outbox DONE 처리를 원자적으로 마무리한다.
        refundOutboxProcessorService.markDone(orderId, refundIdemKey, outboxId);

      } catch (Exception ex) {
        // 실패 원인을 outbox에 기록하고 예외를 유지해 SQS partial failure/retry 경로로 넘긴다.
        refundOutboxProcessorService.markFailed(
            outboxId, ex.getClass().getSimpleName() + ": " + ex.getMessage());
        throw ex;
      }
    }
  }
}
