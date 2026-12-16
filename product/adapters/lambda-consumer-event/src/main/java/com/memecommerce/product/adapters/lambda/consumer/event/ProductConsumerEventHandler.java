package com.memecommerce.product.adapters.lambda.consumer.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.product.adapters.lambda.consumer.event.converter.ProductConsumerEventConverter;
import com.memecommerce.product.contract.app.ProductConsumerEventApplicationServiceV1;
import com.memecommerce.product.contract.event.ProductConsumerEventQueueMessage;
import com.memecommerce.product.wiring.consumer.event.ProductConsumerEventWiring;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ProductConsumerEventHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {

  private final ProductConsumerEventApplicationServiceV1 applicationService;

  public ProductConsumerEventHandler() {
    this(ProductConsumerEventWiring.applicationService());
  }

  public ProductConsumerEventHandler(ProductConsumerEventApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return new SQSBatchResponse(List.of());
    }

    List<BatchItemFailure> failures = new ArrayList<>();
    boolean previousFailed = false;

    for (SQSEvent.SQSMessage record : event.getRecords()) {
      if (record == null) continue;

      // 1) FIFO 배치 실패 이후의 메시지는 다음 수신으로 넘겨 순서를 유지한다.
      if (previousFailed) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        continue;
      }

      try {
        ProductConsumerEventQueueMessage message = ProductConsumerEventConverter.toMessage(record);
        applicationService.consume(message);
      } catch (BusinessException exception) {
        previousFailed = true;
        failures.add(new BatchItemFailure(record.getMessageId()));
        if (context != null && context.getLogger() != null) {
          context
              .getLogger()
              .log(
                  "FAILED productDraftCreated messageId="
                      + record.getMessageId()
                      + " err="
                      + exception.getMessage());
        }
      } catch (Exception exception) {
        previousFailed = true;
        failures.add(new BatchItemFailure(record.getMessageId()));
        if (context != null && context.getLogger() != null) {
          context
              .getLogger()
              .log(
                  "FAILED productDraftCreated messageId="
                      + record.getMessageId()
                      + " err="
                      + exception.getMessage());
        }
      }
    }

    return new SQSBatchResponse(failures);
  }
}
