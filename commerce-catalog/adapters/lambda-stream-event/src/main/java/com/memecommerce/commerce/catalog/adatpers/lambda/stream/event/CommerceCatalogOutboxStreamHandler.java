package com.memecommerce.commerce.catalog.adatpers.lambda.stream.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.StreamsEventResponse;
import com.memecommerce.commerce.catalog.adatpers.lambda.stream.event.converter.CommerceCatalogStreamEventConverter;
import com.memecommerce.commerce.catalog.port.stream.event.CommerceCatalogStreamEventServiceV1;
import com.memecommerce.commerce.catalog.wiring.stream.event.CommerceCatalogStreamEventWiring;
import com.memecommerce.common.error.exception.BusinessException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Commerce Catalog Outbox DynamoDB Stream을 수신하는 AWS Lambda 진입점이다.
 *
 * <p>각 Stream 레코드를 Consumer Handler에 전달하고, 실패한 레코드만 부분 배치 실패 응답으로 반환한다.
 */
public final class CommerceCatalogOutboxStreamHandler
    implements RequestHandler<DynamodbEvent, StreamsEventResponse> {
  private final CommerceCatalogStreamEventServiceV1 applicationService;

  public CommerceCatalogOutboxStreamHandler() {
    this(CommerceCatalogStreamEventWiring.service());
  }

  public CommerceCatalogOutboxStreamHandler(
      CommerceCatalogStreamEventServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public StreamsEventResponse handleRequest(DynamodbEvent event, Context context) {
    // 1) 실패한 Stream 레코드 식별자 수집
    List<StreamsEventResponse.BatchItemFailure> failures = new ArrayList<>();

    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return new StreamsEventResponse(failures);
    }

    // 2) DynamoDB Stream 레코드를 개별 처리
    for (DynamodbEvent.DynamodbStreamRecord record : event.getRecords()) {
      try {
        CommerceCatalogStreamEventConverter.toCommand(record)
            .ifPresent(applicationService::publish);
      } catch (BusinessException exception) {
        logFailure(context, record, exception);
        String itemIdentifier = resolveItemIdentifier(record);
        failures.add(new StreamsEventResponse.BatchItemFailure(itemIdentifier));
      } catch (RuntimeException exception) {
        logFailure(context, record, exception);
        String itemIdentifier = resolveItemIdentifier(record);
        failures.add(new StreamsEventResponse.BatchItemFailure(itemIdentifier));
      }
    }

    // 3) 실패한 레코드만 Lambda에 반환하여 재시도
    return new StreamsEventResponse(failures);
  }

  private String resolveItemIdentifier(DynamodbEvent.DynamodbStreamRecord record) {
    if (record == null || record.getEventID() == null || record.getEventID().isBlank()) {
      throw new IllegalArgumentException("DynamoDB stream eventID must not be blank");
    }

    return record.getEventID();
  }

  private void logFailure(
      Context context, DynamodbEvent.DynamodbStreamRecord record, RuntimeException exception) {
    if (context == null || context.getLogger() == null) return;

    String eventId = record == null ? "unknown" : record.getEventID();

    context
        .getLogger()
        .log(
            "[CommerceCatalogOutboxStreamHandler] "
                + "failed to consume stream record."
                + " eventId="
                + eventId
                + ", exception="
                + exception.getClass().getSimpleName()
                + ", message="
                + exception.getMessage()
                + System.lineSeparator());
  }
}
