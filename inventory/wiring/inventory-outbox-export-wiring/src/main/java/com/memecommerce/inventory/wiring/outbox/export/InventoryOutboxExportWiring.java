package com.memecommerce.inventory.wiring.outbox.export;

import com.memecommerce.inventory.infra.outbox.export.adapter.InventoryOutboxOutboundAdapterV1;
import com.memecommerce.inventory.infra.outbox.export.service.InventoryOutboxOutboundPortImplV1;
import com.memecommerce.inventory.infra.outbox.export.validator.InventoryValidator;
import com.memecommerce.inventory.port.event.export.service.InventoryOutboxOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class InventoryOutboxExportWiring {
  private InventoryOutboxExportWiring(){}
  private static final String INVENTORY_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("INVENTORY_OUTBOX_TABLE_NAME"))
          .or(() -> Optional.ofNullable(System.getenv("INVENTORY_OUTBOX_TABLE")))
          .orElse("memeowhub-inventory-outbox-dev");
  private static volatile InventoryOutboxOutboundPortV1 cachedOutboundPort;
  private static volatile InventoryOutboxOutboundAdapterV1 cachedAdapter;
  private static volatile InventoryValidator cachedValidator;
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static InventoryOutboxOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient) {
    InventoryOutboxOutboundPortV1 local = cachedOutboundPort;
    if (local != null) {
      return local;
    }
    synchronized (InventoryOutboxExportWiring.class) {
      if (cachedOutboundPort == null) {
        cachedOutboundPort = new InventoryOutboxOutboundPortImplV1(
            clock(), adapter(dynamoDbClient)
        );
      }
      return cachedOutboundPort;
    }
  }

  private static InventoryOutboxOutboundAdapterV1 adapter(DynamoDbClient dynamoDbClient) {
    InventoryOutboxOutboundAdapterV1 local = cachedAdapter;
    if (local != null) {
      return local;
    }
    synchronized (InventoryOutboxExportWiring.class) {
      if (cachedAdapter == null) {
        cachedAdapter = new InventoryOutboxOutboundAdapterV1(
            dynamoDbClient, INVENTORY_OUTBOX_TABLE, validator()
        );
      }
      return cachedAdapter;
    }
  }

  private static InventoryValidator validator() {
    InventoryValidator local = cachedValidator;
    if (local != null) {
      return local;
    }
    synchronized (InventoryOutboxExportWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new InventoryValidator();
      }
      return cachedValidator;
    }
  }
}
