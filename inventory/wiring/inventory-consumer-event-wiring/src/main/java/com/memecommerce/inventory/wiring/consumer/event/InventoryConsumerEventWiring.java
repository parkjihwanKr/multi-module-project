package com.memecommerce.inventory.wiring.consumer.event;

import com.memecommerce.inventory.infra.consumer.event.repository.InventoryAtomicRepositoryV1;
import com.memecommerce.inventory.infra.consumer.event.repository.InventoryOutboxConsumerRepositoryV1;
import com.memecommerce.inventory.infra.consumer.event.repository.InventoryReservationReleaseInboxRepositoryV1;
import com.memecommerce.inventory.infra.consumer.event.service.InventoryOutboxConsumeProcessorServiceImplV1;
import com.memecommerce.inventory.port.consumer.event.service.InventoryOutboxConsumeProcessorServiceV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class InventoryConsumerEventWiring {
  private InventoryConsumerEventWiring(){}
  private static final String INVENTORY_TABLE
      = Optional.ofNullable(System.getenv("INVENTORY_TABLE"))
      .orElse("memeowhub-inventories-dev");
  private static final String INVENTORY_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("INVENTORY_OUTBOX_TABLE_NAME"))
          .or(() -> Optional.ofNullable(System.getenv("INVENTORY_OUTBOX_TABLE")))
          .orElse("memeowhub-inventory-outbox-dev");
  private static final String INVENTORY_RESERVATION_RELEASE_INBOX_TABLE =
      Optional.ofNullable(System.getenv("INVENTORY_RESERVATION_RELEASE_INBOX_TABLE"))
          .orElse("memeowhub-inventory-reservation-release-inbox-dev");
  private static volatile InventoryOutboxConsumeProcessorServiceV1 cachedService;

  public static InventoryOutboxConsumeProcessorServiceV1 consumeProcessorService() {
    InventoryOutboxConsumeProcessorServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (InventoryConsumerEventWiring.class) {
      if (cachedService == null) {
        DynamoDbClient dynamoDbClient = AwsDdbClients.ddbClient();
        cachedService = new InventoryOutboxConsumeProcessorServiceImplV1(
            Clock.systemUTC(),
            new InventoryOutboxConsumerRepositoryV1(dynamoDbClient, INVENTORY_OUTBOX_TABLE),
            new InventoryAtomicRepositoryV1(dynamoDbClient, INVENTORY_TABLE),
            new InventoryReservationReleaseInboxRepositoryV1(
                dynamoDbClient, INVENTORY_TABLE, INVENTORY_RESERVATION_RELEASE_INBOX_TABLE));
      }
      return cachedService;
    }
  }
}
