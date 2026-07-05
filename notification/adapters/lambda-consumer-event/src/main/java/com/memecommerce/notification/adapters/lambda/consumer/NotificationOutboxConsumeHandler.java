package com.memecommerce.notification.adapters.lambda.consumer;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.notification.adapters.lambda.consumer.converter.NotificationOutboxConsumeConverter;
import com.memecommerce.notification.port.consumer.event.service.NotificationConsumerEventServiceV1;
import com.memecommerce.notification.port.consumer.event.usecase.message.NotificationOutboxQueueMessage;
import com.memecommerce.notification.wiring.consumer.event.NotificationConsumerEventWiring;
import java.util.ArrayList;
import java.util.List;

public class NotificationOutboxConsumeHandler
    implements RequestHandler<SQSEvent, SQSBatchResponse> {

  private final NotificationConsumerEventServiceV1 service;

  public NotificationOutboxConsumeHandler() {
    this(NotificationConsumerEventWiring.service());
  }

  public NotificationOutboxConsumeHandler(NotificationConsumerEventServiceV1 service) {
    this.service = service;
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
        NotificationOutboxQueueMessage message = NotificationOutboxConsumeConverter.toMessage(record);
        service.consume(message);
      } catch (Exception e) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        if (context != null && context.getLogger() != null) {
          context.getLogger().log(
              "FAILED messageId=" + record.getMessageId() + " err=" + e.getMessage());
        }
      }
    }

    return new SQSBatchResponse(failures);
  }
}
