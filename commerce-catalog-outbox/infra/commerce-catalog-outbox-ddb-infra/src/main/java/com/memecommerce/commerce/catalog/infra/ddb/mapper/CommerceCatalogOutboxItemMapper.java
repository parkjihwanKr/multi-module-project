package com.memecommerce.commerce.catalog.infra.ddb.mapper;

import com.memecommerce.commerce.catalog.infra.ddb.schema.CommerceCatalogOutboxDdbSchema;
import com.memecommerce.commerce.catalog.outbox.contract.CommerceCatalogOutboxStatusValue;
import com.memecommerce.commerce.catalog.outbox.port.usecase.command.CreateCommerceCatalogOutboxCommand;
import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class CommerceCatalogOutboxItemMapper {
  public static Map<String, AttributeValue> toItem(
      CreateCommerceCatalogOutboxCommand command,
      Instant now) {
    String nowText = now.toString();
    return Map.of(
        CommerceCatalogOutboxDdbSchema.FIELD_ID,
        AttributeValue.fromS(command.getOutboxId()),
        CommerceCatalogOutboxDdbSchema.FIELD_SOURCE_TYPE,
        AttributeValue.fromS(command.getSourceDomain()),
        CommerceCatalogOutboxDdbSchema.FIELD_SOURCE_ID,
        AttributeValue.fromS(command.getSourceId()),
        CommerceCatalogOutboxDdbSchema.FIELD_EVENT_TYPE,
        AttributeValue.fromS(command.getSourceEventType()),
        CommerceCatalogOutboxDdbSchema.FIELD_PAYLOAD,
        AttributeValue.fromS(command.getPayloadJson()),
        CommerceCatalogOutboxDdbSchema.FIELD_STATUS,
        AttributeValue.fromS(CommerceCatalogOutboxStatusValue.PENDING),
        CommerceCatalogOutboxDdbSchema.FIELD_RETRY_COUNT,
        AttributeValue.fromN("0"),
        CommerceCatalogOutboxDdbSchema.FIELD_CREATED_AT,
        AttributeValue.fromS(nowText),
        CommerceCatalogOutboxDdbSchema.FIELD_UPDATED_AT,
        AttributeValue.fromS(nowText),
        CommerceCatalogOutboxDdbSchema.FIELD_AVAILABLE_AT,
        AttributeValue.fromS(nowText));
  }
}
