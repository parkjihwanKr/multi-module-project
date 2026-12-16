package com.memecommerce.reservation.infra.export.repository;

import static com.memecommerce.reservation.infra.export.constants.ReservationDdbSchema.FIELD_ORDER_ID;
import com.memecommerce.reservation.domain.entity.InventoryReservation;
import com.memecommerce.reservation.infra.export.validator.ReservationOutboundValidator;
import java.util.Optional;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;

public class ReservationQueryDdbOutboundAdapterV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final ReservationOutboundValidator validator;

  public ReservationQueryDdbOutboundAdapterV1(
      DynamoDbClient dynamoDbClient, String table,
      ReservationOutboundValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
    this.validator = validator;
  }

  public Optional<InventoryReservation> findById(String orderId) {
    validator.validateOrderId(orderId);
    Map<String, AttributeValue> item = dynamoDbClient.getItem(GetItemRequest.builder()
        .tableName(table)
        .key(Map.of(FIELD_ORDER_ID, AttributeValue.fromS(orderId)))
        .consistentRead(true)
        .build()).item();
    if (item == null || item.isEmpty()) return Optional.empty();
    return Optional.of(ReservationCommandOutboundDdbAdapterV1.toDomain(item));
  }
}
