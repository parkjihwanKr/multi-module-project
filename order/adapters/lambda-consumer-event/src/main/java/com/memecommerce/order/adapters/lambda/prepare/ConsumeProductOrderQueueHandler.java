package com.memecommerce.order.adapters.lambda.prepare;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.contract.app.ProductOrderQueueApplicationServiceV1;
import com.memecommerce.order.contract.usecase.request.ConsumeProductOrderRequest;
import com.memecommerce.order.wiring.prepare.ProductOrderQueueWiring;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class ConsumeProductOrderQueueHandler
    implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final ProductOrderQueueApplicationServiceV1 applicationService;

  public ConsumeProductOrderQueueHandler() {
    this(ProductOrderQueueWiring.intake());
  }

  public ConsumeProductOrderQueueHandler(ProductOrderQueueApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    List<SQSBatchResponse.BatchItemFailure> failures = new ArrayList<>();
    boolean stopped = false;
    for (SQSEvent.SQSMessage message : event.getRecords()) {
      // 1) FIFO 순서와 실행 시간을 고려하여 남은 메시지를 재전달한다.
      int remaining = context.getRemainingTimeInMillis();
      if (stopped || (remaining > 0 && remaining < 5000)) {
        failures.add(new SQSBatchResponse.BatchItemFailure(message.getMessageId()));
        stopped = true;
        continue;
      }
      try {
        // 2) 업무 처리와 접수 상태 기록은 app에 위임한다.
        applicationService.consume(
            ConsumeProductOrderRequest.of(message.getBody(), receiveCount(message)));
        log.info("event=product_order_message_completed messageId={}", message.getMessageId());
      } catch (BusinessException exception) {
        log.error(
            "event=product_order_message_retry messageId={}", message.getMessageId(), exception);
        failures.add(new SQSBatchResponse.BatchItemFailure(message.getMessageId()));
        stopped = true;
      } catch (Exception exception) {
        log.error(
            "event=product_order_message_retry messageId={}", message.getMessageId(), exception);
        failures.add(new SQSBatchResponse.BatchItemFailure(message.getMessageId()));
        stopped = true;
      }
    }
    return new SQSBatchResponse(failures);
  }

  private static int receiveCount(SQSEvent.SQSMessage message) {
    String count =
        message.getAttributes() == null
            ? null
            : message.getAttributes().get("ApproximateReceiveCount");
    try {
      return count == null ? 1 : Math.max(1, Integer.parseInt(count));
    } catch (NumberFormatException exception) {
      log.warn("SQS 수신 횟수 형식이 올바르지 않습니다. messageId={}", message.getMessageId());
      return 1;
    }
  }
}
