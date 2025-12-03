package com.memecommerce.order.api.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.infra.order.factory.OrderPaidProcessorServiceFactory;
import com.memecommerce.order.domain.converter.OrderPaidMessageSpec;
import com.memecommerce.order.domain.service.OrderPaidProcessorServiceV1;
import com.memecommerce.product.domain.service.InventoryServiceV1;
import com.memecommerce.product.infra.factory.ProductServiceFactory;

public class OrderPaidConsumerHandler implements RequestHandler<SQSEvent, Void> {

  private static final ObjectMapper OM = new ObjectMapper();
  private static final OrderPaidProcessorServiceV1 orderPaidProcessorService
      = OrderPaidProcessorServiceFactory.fromEnv();
  private static final InventoryServiceV1 inventoryService
      = ProductServiceFactory.inventoryFromEnv();
  @Override
  public Void handleRequest(SQSEvent event, Context context) {
    long t0 = System.nanoTime();
    var logger = context.getLogger();

    for (SQSEvent.SQSMessage record : event.getRecords()) {
      try {
        String body = record.getBody();
        logger.log("Received SQS messageId=" + record.getMessageId() + ", body=" + body);

        // JSON → OrderPaidMessageSpec 역직렬화
        OrderPaidMessageSpec message = OM.readValue(body, OrderPaidMessageSpec.class);

        // eventType 검사 (필요하면)
        if (!"ORDER_PAID".equals(message.getEventType())) {
          logger.log("Skip message with eventType=" + message.getEventType());
          continue;
        }

        // 실제 도메인 처리
        orderPaidProcessorService.process(message);
      } catch (Exception e) {
        logger.log("Failed to process SQS messageId=" + record.getMessageId()
            + " error=" + e.getMessage());
        // 예외를 던지면 이 batch 전체가 실패 → SQS 재시도 → maxReceiveCount 넘으면 DLQ로 이동
        throw new RuntimeException("Failed to process SQS batch", e);
      }
    }

    return null;
  }
}
