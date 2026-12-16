package com.memecommerce.notification.adapters.lambda.consumer;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.notification.adapters.lambda.consumer.converter.NotificationOutboxConsumeConverter;
import com.memecommerce.notification.port.consumer.event.service.NotificationConsumerEventServiceV1;
import com.memecommerce.notification.port.consumer.event.usecase.message.NotificationOutboxQueueMessage;
import com.memecommerce.notification.wiring.consumer.event.NotificationConsumerEventWiring;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class NotificationOutboxConsumeHandler
    implements RequestHandler<SQSEvent, SQSBatchResponse> {

  private final NotificationConsumerEventServiceV1 applicationService;

  public NotificationOutboxConsumeHandler() {
    this(NotificationConsumerEventWiring.service());
  }

  public NotificationOutboxConsumeHandler(NotificationConsumerEventServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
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
        NotificationOutboxQueueMessage message =
            NotificationOutboxConsumeConverter.toMessage(record);
        applicationService.consume(message);
      } catch (BusinessException exception) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        if (context != null && context.getLogger() != null) {
          context
              .getLogger()
              .log("FAILED messageId=" + record.getMessageId() + " err=" + exception.getMessage());
        }
      } catch (Exception exception) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        if (context != null && context.getLogger() != null) {
          context
              .getLogger()
              .log("FAILED messageId=" + record.getMessageId() + " err=" + exception.getMessage());
        }
      }
    }

    return new SQSBatchResponse(failures);
  }
}
