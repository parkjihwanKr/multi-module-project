package com.memecommerce.order.adapters.lambda.prepare;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.api.converter.OrderApiConverter;
import com.memecommerce.order.api.dto.OrderRequestDto;
import com.memecommerce.order.contract.app.PrepareOrderApplicationServiceV1;
import com.memecommerce.order.contract.queue.ProductOrderQueuePort;
import com.memecommerce.order.contract.queue.QueuedProductOrder;
import com.memecommerce.order.contract.usecase.response.PrepareOrderLineResponse;
import com.memecommerce.order.wiring.prepare.PrepareOrderWiring;
import com.memecommerce.order.wiring.prepare.ProductOrderQueueWiring;
import com.memecommerce.platform.json.JsonMapperFactory;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class ConsumeProductOrderQueueHandler implements RequestHandler<SQSEvent, Void> {
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static final int MAX_RECEIVE_COUNT = 4; // 최초 처리 + 재시도 3회
  private final PrepareOrderApplicationServiceV1 applicationService;
  private final ProductOrderQueuePort queue;

  public ConsumeProductOrderQueueHandler() {
    this(PrepareOrderWiring.applicationService(), ProductOrderQueueWiring.queue());
  }

  public ConsumeProductOrderQueueHandler(
      PrepareOrderApplicationServiceV1 applicationService, ProductOrderQueuePort queue) {
    this.applicationService = applicationService;
    this.queue = queue;
  }

  @Override
  public Void handleRequest(SQSEvent event, Context context) {
    for (SQSEvent.SQSMessage message : event.getRecords()) {
      long started = System.nanoTime();
      QueuedProductOrder order;
      try {
        order = OM.readValue(message.getBody(), QueuedProductOrder.class);
        if (queue.getStatus(order.requestId(), order.orderedSub()).isEmpty())
          throw new IllegalStateException("주문 접수 상태가 없습니다: " + order.requestId());
        OrderRequestDto.PrepareLineDto dto =
            OM.readValue(order.requestBody(), OrderRequestDto.PrepareLineDto.class);
        if (dto.getItems() == null
            || dto.getItems().size() != 1
            || !"PRODUCT".equals(dto.getItems().get(0).getTargetType())
            || !order.productId().equals(dto.getItems().get(0).getTargetId()))
          throw new IllegalArgumentException("상품별 주문 메시지가 올바르지 않습니다.");

        // 1) 같은 상품 그룹의 메시지를 한 건씩 처리한다.
        PrepareOrderLineResponse result =
            applicationService.prepareLine(
                OrderApiConverter.toPrepareLineRequest(dto, order.orderedSub(), order.requestId()));
        queue.succeeded(order.requestId(), order.orderedSub(), result.getOrderId());
        log.info(
            "event=order_queue_processing_succeeded requestId={} productId={} orderId={}"
                + " receiveCount={} elapsedMs={}",
            order.requestId(),
            order.productId(),
            result.getOrderId(),
            receiveCount(message),
            (System.nanoTime() - started) / 1_000_000);
      } catch (BusinessException exception) {
        if (exception.getStatus() == 409) {
          if (receiveCount(message) >= MAX_RECEIVE_COUNT) {
            order = readOrder(message);
            queue.failed(order.requestId(), order.orderedSub(), exception.getErrorCode());
            log.warn(
                "event=order_queue_processing_failed requestId={} productId={} reason={}"
                    + " receiveCount={} destination=DLQ elapsedMs={}",
                order.requestId(),
                order.productId(),
                exception.getErrorCode(),
                receiveCount(message),
                (System.nanoTime() - started) / 1_000_000);
          } else {
            log.warn(
                "event=order_queue_processing_retry requestId={} reason={} receiveCount={}",
                readOrder(message).requestId(),
                exception.getErrorCode(),
                receiveCount(message));
          }
          throw exception;
        }

        // 2) 재고 부족 등 확정된 비즈니스 실패는 다음 주문을 진행할 수 있게 기록한다.
        order = readOrder(message);
        queue.failed(order.requestId(), order.orderedSub(), exception.getErrorCode());
        log.info(
            "event=order_queue_processing_failed requestId={} productId={} reason={}"
                + " receiveCount={} destination=RECEIPT elapsedMs={}",
            order.requestId(),
            order.productId(),
            exception.getErrorCode(),
            receiveCount(message),
            (System.nanoTime() - started) / 1_000_000);
      } catch (Exception exception) {
        log.error("queued product order failed", exception);
        if (receiveCount(message) >= MAX_RECEIVE_COUNT) {
          order = readOrder(message);
          queue.failed(order.requestId(), order.orderedSub(), "PROCESSING_FAILED");
          log.warn(
              "event=order_queue_processing_failed requestId={} productId={}"
                  + " reason=PROCESSING_FAILED receiveCount={} destination=DLQ elapsedMs={}",
              order.requestId(),
              order.productId(),
              receiveCount(message),
              (System.nanoTime() - started) / 1_000_000);
        } else {
          log.warn("event=order_queue_processing_retry receiveCount={}", receiveCount(message));
        }
        throw new IllegalStateException("주문 대기열 처리에 실패했습니다.", exception);
      }
    }
    return null;
  }

  private static QueuedProductOrder readOrder(SQSEvent.SQSMessage message) {
    try {
      return OM.readValue(message.getBody(), QueuedProductOrder.class);
    } catch (Exception exception) {
      throw new IllegalStateException("주문 대기열 메시지를 읽을 수 없습니다.", exception);
    }
  }

  private static int receiveCount(SQSEvent.SQSMessage message) {
    String count =
        message.getAttributes() == null
            ? null
            : message.getAttributes().get("ApproximateReceiveCount");
    try {
      return count == null ? 1 : Integer.parseInt(count);
    } catch (NumberFormatException ignored) {
      return 1;
    }
  }
}
