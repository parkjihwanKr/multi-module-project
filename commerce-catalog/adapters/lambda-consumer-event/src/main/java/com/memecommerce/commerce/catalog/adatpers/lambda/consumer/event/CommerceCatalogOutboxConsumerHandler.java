package com.memecommerce.commerce.catalog.adatpers.lambda.consumer.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.commerce.catalog.adatpers.lambda.consumer.event.converter.CommerceCatalogOutboxConsumerCommandConverter;
import com.memecommerce.commerce.catalog.port.consumer.event.service.CommerceCatalogConsumerEventServiceV1;
import com.memecommerce.commerce.catalog.port.consumer.event.usecase.command.ProjectCommerceCatalogCommand;
import com.memecommerce.commerce.catalog.wiring.consumer.event.CommerceCatalogConsumerEventWiring;
import com.memecommerce.common.error.exception.BusinessException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Consumes the validated commerce-catalog outbox messages published by the stream Lambda. */
public final class CommerceCatalogOutboxConsumerHandler
    implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final CommerceCatalogConsumerEventServiceV1 applicationService;

  public CommerceCatalogOutboxConsumerHandler() {
    this(CommerceCatalogConsumerEventWiring.service());
  }

  public CommerceCatalogOutboxConsumerHandler(
      CommerceCatalogConsumerEventServiceV1 applicationService) {
    this.applicationService =
        Objects.requireNonNull(applicationService, "service must not be null");
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return new SQSBatchResponse(List.of());
    }

    List<SQSBatchResponse.BatchItemFailure> failures = new ArrayList<>();
    for (SQSEvent.SQSMessage record : event.getRecords()) {
      if (record == null) continue;
      try {
        ProjectCommerceCatalogCommand command =
            CommerceCatalogOutboxConsumerCommandConverter.toCommand(record.getBody());
        applicationService.projection(command);
      } catch (BusinessException exception) {
        failures.add(new SQSBatchResponse.BatchItemFailure(record.getMessageId()));
        logFailure(context, record, exception);
      } catch (RuntimeException exception) {
        failures.add(new SQSBatchResponse.BatchItemFailure(record.getMessageId()));
        logFailure(context, record, exception);
      }
    }
    return new SQSBatchResponse(failures);
  }

  private static void logFailure(
      Context context, SQSEvent.SQSMessage record, RuntimeException exception) {
    if (context == null || context.getLogger() == null) return;
    context
        .getLogger()
        .log(
            "[CommerceCatalogOutboxConsumerHandler] failed messageId="
                + record.getMessageId()
                + ", message="
                + exception.getMessage());
  }
}
