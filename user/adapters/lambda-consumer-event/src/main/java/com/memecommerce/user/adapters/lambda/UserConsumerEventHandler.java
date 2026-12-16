package com.memecommerce.user.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.user.adapters.lambda.converter.UserConsumerEventConverter;
import com.memecommerce.user.contract.app.UserConsumerEventApplicationServiceV1;
import com.memecommerce.user.contract.usecase.message.UserConsumerEventQueueMessage;
import com.memecommerce.user.wiring.consumer.event.UserConsumerEventWiring;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class UserConsumerEventHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {

  private final UserConsumerEventApplicationServiceV1 applicationService;

  public UserConsumerEventHandler() {
    this(UserConsumerEventWiring.applicationService());
  }

  public UserConsumerEventHandler(UserConsumerEventApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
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
        UserConsumerEventQueueMessage message = UserConsumerEventConverter.toMessage(record);
        applicationService.consume(message);
      } catch (BusinessException exception) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        if (context != null && context.getLogger() != null) {
          context
              .getLogger()
              .log(
                  "FAILED UserConsumerEventHandler messageId="
                      + record.getMessageId()
                      + " err="
                      + exception.getMessage());
        }
      } catch (Exception exception) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        if (context != null && context.getLogger() != null) {
          context
              .getLogger()
              .log(
                  "FAILED UserConsumerEventHandler messageId="
                      + record.getMessageId()
                      + " err="
                      + exception.getMessage());
        }
      }
    }

    return new SQSBatchResponse(failures);
  }
}
