package com.memecommerce.product.adapters.lambda.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.notification.adapters.lambda.wiring.NotificationWiring;
import com.memecommerce.product.adapters.lambda.event.converter.ProductDraftCreatedConsumeConverter;
import com.memecommerce.product.contract.app.ProductEventApplicationServiceV1;
import com.memecommerce.product.contract.event.ProductDraftCreatedQueueMessage;
import com.memecommerce.product.wiring.event.ProductEventWiring;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ProductDraftCreatedConsumeHandler
    implements RequestHandler<SQSEvent, SQSBatchResponse> {

  private final ProductEventApplicationServiceV1 productEventApplicationService;

  public ProductDraftCreatedConsumeHandler() {
    this(ProductEventWiring.productEventApplicationService(
        NotificationWiring.commandOutboundPort()
    ));
  }

  public ProductDraftCreatedConsumeHandler(
      ProductEventApplicationServiceV1 productEventApplicationService) {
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
        ProductDraftCreatedQueueMessage message =
            ProductDraftCreatedConsumeConverter.toMessage(record);
        productEventApplicationService.consumeDraftCreated(message);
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
