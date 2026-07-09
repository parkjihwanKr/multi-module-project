package com.memecommerce.product.adapters.lambda.consumer.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.product.adapters.lambda.consumer.event.converter.ProductConsumerEventConverter;
import com.memecommerce.product.contract.app.ProductConsumerEventApplicationServiceV1;
import com.memecommerce.product.contract.event.ProductConsumerEventQueueMessage;
import com.memecommerce.product.wiring.consumer.event.ProductConsumerEventWiring;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ProductConsumerEventHandler
    implements RequestHandler<SQSEvent, SQSBatchResponse> {

  private final ProductConsumerEventApplicationServiceV1 productEventApplicationService;

  public ProductConsumerEventHandler() {
    this(ProductConsumerEventWiring.applicationService());
  }

  public ProductConsumerEventHandler(
      ProductConsumerEventApplicationServiceV1 productEventApplicationService) {
    this.productEventApplicationService = Objects.requireNonNull(productEventApplicationService);
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return new SQSBatchResponse(List.of());
    }

    List<BatchItemFailure> failures = new ArrayList<>();

    for (SQSEvent.SQSMessage record : event.getRecords()) {
      if (record == null) continue;

      try {
        ProductConsumerEventQueueMessage message =
            ProductConsumerEventConverter.toMessage(record);
        productEventApplicationService.consume(message);
      } catch (Exception e) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        if (context != null && context.getLogger() != null) {
          context.getLogger().log(
              "FAILED productDraftCreated messageId="
                  + record.getMessageId()
                  + " err="
                  + e.getMessage());
        }
      }
    }

    return new SQSBatchResponse(failures);
  }
}
