package com.memecommerce.reservation.infra.outbox;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

@Deprecated
public class InventoryReservationOutboxRepositoryImplV1
    extends InventoryReservationOutboxRepositoryV1 {

  public InventoryReservationOutboxRepositoryImplV1(DynamoDbClient ddb, String table) {
    super(ddb, table);
  }
}
