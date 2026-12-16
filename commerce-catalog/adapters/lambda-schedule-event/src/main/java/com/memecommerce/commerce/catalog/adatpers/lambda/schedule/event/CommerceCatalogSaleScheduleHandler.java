package com.memecommerce.commerce.catalog.adatpers.lambda.schedule.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.fasterxml.jackson.core.type.TypeReference;
import com.memecommerce.commerce.catalog.contract.app.CommerceCatalogSaleScheduleApplicationServiceV1;
import com.memecommerce.commerce.catalog.contract.usecase.request.ProcessCommerceCatalogSaleScheduleRequest;
import com.memecommerce.commerce.catalog.wiring.schedule.event.CommerceCatalogScheduleEventWiring;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class CommerceCatalogSaleScheduleHandler
    implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final CommerceCatalogSaleScheduleApplicationServiceV1 applicationService;

  public CommerceCatalogSaleScheduleHandler() {
    this(CommerceCatalogScheduleEventWiring.applicationService());
  }

  public CommerceCatalogSaleScheduleHandler(
      CommerceCatalogSaleScheduleApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return new SQSBatchResponse(List.of());
    }
    List<SQSBatchResponse.BatchItemFailure> failures = new ArrayList<>();
    for (SQSEvent.SQSMessage message : event.getRecords()) {
      if (message == null) continue;
      try {
        Map<String, String> payload =
            JsonMapperFactory.defaultMapper()
                .readValue(message.getBody(), new TypeReference<>() {});
        applicationService.process(
            ProcessCommerceCatalogSaleScheduleRequest.of(
                required(payload, "sourceType"),
                required(payload, "sourceId"),
                required(payload, "action"),
                Instant.parse(required(payload, "saleStartAt")),
                Instant.parse(required(payload, "saleEndAt"))));
      } catch (BusinessException exception) {
        failures.add(new SQSBatchResponse.BatchItemFailure(message.getMessageId()));
        if (context != null && context.getLogger() != null) {
          context
              .getLogger()
              .log(
                  "[CommerceCatalogSaleScheduleHandler] failed messageId="
                      + message.getMessageId()
                      + ", receiveCount="
                      + receiveCount(message)
                      + ", message="
                      + exception.getMessage());
        }
      } catch (Exception exception) {
        failures.add(new SQSBatchResponse.BatchItemFailure(message.getMessageId()));
        if (context != null && context.getLogger() != null) {
          context
              .getLogger()
              .log(
                  "[CommerceCatalogSaleScheduleHandler] failed messageId="
                      + message.getMessageId()
                      + ", receiveCount="
                      + receiveCount(message)
                      + ", message="
                      + exception.getMessage());
        }
      }
    }
    return new SQSBatchResponse(failures);
  }

  private static String required(Map<String, String> event, String field) {
    String value = event == null ? null : event.get(field);
    if (value == null || value.isBlank())
      throw new IllegalArgumentException(field + " must not be blank");
    return value;
  }

  private static String receiveCount(SQSEvent.SQSMessage message) {
    if (message.getAttributes() == null) {
      return "unknown";
    }
    return message.getAttributes().getOrDefault("ApproximateReceiveCount", "unknown");
  }
}
