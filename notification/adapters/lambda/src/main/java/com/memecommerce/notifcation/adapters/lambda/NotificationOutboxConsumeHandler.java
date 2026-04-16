package com.memecommerce.notifcation.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.notifcation.adapters.lambda.converter.NotificationOutboxConsumeConverter;
import com.memecommerce.notifcation.adapters.lambda.wiring.NotificationWiring;
import com.memecommerce.notifcation.port.app.NotificationEventApplicationServiceV1;
import com.memecommerce.notifcation.port.usecase.sqs.event.NotificationOutboxQueueMessage;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class NotificationOutboxConsumeHandler
    implements RequestHandler<SQSEvent, SQSBatchResponse> {

  private final NotificationEventApplicationServiceV1 notificationEventApplicationService;

  public NotificationOutboxConsumeHandler() {
    this(NotificationWiring.notificationEventApplicationService());
  }

  public NotificationOutboxConsumeHandler(
      NotificationEventApplicationServiceV1 notificationEventApplicationService) {
    this.notificationEventApplicationService =
        Objects.requireNonNull(notificationEventApplicationService);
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
        notificationEventApplicationService.consumeOutbox(message);
      } catch (Exception e) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        if (context != null && context.getLogger() != null) {
          context.getLogger().log(
              "FAILED messageId=" + record.getMessageId() + " err=" + e.getMessage()
          );
        }
      }
    }

    return new SQSBatchResponse(failures);
  }
}
