package com.memecommerce.commerce.catalog.adapters.lambda;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.commerce.catalog.api.converter.CommerceCatalogOutboxStreamCommandConverter;
import com.memecommerce.commerce.catalog.port.app.CommerceCatalogEventApplicationServiceV1;
import com.memecommerce.commerce.catalog.port.usecase.command.ProjectCommerceCatalogCommand;
import java.util.Map;
import java.util.Objects;

/**
 * Commerce Catalog Outbox의 단일 DynamoDB Stream 레코드를 소비한다.
 *
 * <p>AWS Lambda 실행 진입점은 아니며, Stream Handler가 전달한 레코드를
 * CommerceCatalog Projection 요청으로 변환하여 Application 계층으로 전달한다.</p>
 */
public final class CommerceCatalogOutboxConsumerHandler {

  private static final String EVENT_NAME_INSERT = "INSERT";

  private final CommerceCatalogEventApplicationServiceV1 commerceCatalogEventApplicationService;

  public CommerceCatalogOutboxConsumerHandler(
      CommerceCatalogEventApplicationServiceV1 commerceCatalogEventApplicationService){
    this.commerceCatalogEventApplicationService = commerceCatalogEventApplicationService;
  }

  public void consume(DynamodbEvent.DynamodbStreamRecord record) {
    Objects.requireNonNull(record, "record must not be null");

    // 1) Outbox 신규 생성 이벤트만 처리
    if (!isInsertEvent(record)) return;

    // 2) DynamoDB Stream의 NewImage 확인
    Map<String, AttributeValue> newImage = requireNewImage(record);

    // 3) Stream 레코드를 Application Command로 변환
    ProjectCommerceCatalogCommand command
        = CommerceCatalogOutboxStreamCommandConverter.toCommand(newImage);

    // 4) CommerceCatalog Projection 생성·수정 요청
    commerceCatalogEventApplicationService.project(command);
  }

  private boolean isInsertEvent(DynamodbEvent.DynamodbStreamRecord record) {
    return EVENT_NAME_INSERT.equals(record.getEventName());
  }

  private Map<String, AttributeValue> requireNewImage(DynamodbEvent.DynamodbStreamRecord record) {
    if (record.getDynamodb() == null)
      throw new IllegalArgumentException("DynamoDB stream entity must not be null");

    Map<String, AttributeValue> newImage =
        record.getDynamodb().getNewImage();

    if (newImage == null || newImage.isEmpty()) {
      throw new IllegalArgumentException(
          "DynamoDB stream newImage must not be empty");
    }

    return newImage;
  }
}