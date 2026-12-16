package com.memecommerce.inventory.wiring.outbox.export;

import com.memecommerce.inventory.infra.outbox.export.adapter.InventoryOutboxOutboundAdapterV1;
import com.memecommerce.inventory.infra.outbox.export.service.InventoryOutboxOutboundPortImplV1;
import com.memecommerce.inventory.infra.outbox.export.validator.InventoryValidator;
import com.memecommerce.inventory.port.event.export.service.InventoryOutboxOutboundPortV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class InventoryOutboxExportWiring {
  private InventoryOutboxExportWiring(){}
  private static final String INVENTORY_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("INVENTORY_OUTBOX_TABLE_NAME"))
          .or(() -> Optional.ofNullable(System.getenv("INVENTORY_OUTBOX_TABLE")))
          .orElse("memeowhub-inventory-outbox-dev");
  private static final LazyWiring<InventoryOutboxOutboundPortV1> cachedOutboundPort =
      new LazyWiring<>(InventoryOutboxExportWiring.class);
  private static final LazyWiring<InventoryOutboxOutboundAdapterV1> cachedAdapter =
      new LazyWiring<>(InventoryOutboxExportWiring.class);
  private static final LazyWiring<InventoryValidator> cachedValidator =
      new LazyWiring<>(InventoryOutboxExportWiring.class);
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static InventoryOutboxOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient) {
    return cachedOutboundPort.get(
        () -> new InventoryOutboxOutboundPortImplV1(clock(), adapter(dynamoDbClient)));
  }

  private static InventoryOutboxOutboundAdapterV1 adapter(DynamoDbClient dynamoDbClient) {
    return cachedAdapter.get(
        () ->
            new InventoryOutboxOutboundAdapterV1(
                dynamoDbClient, INVENTORY_OUTBOX_TABLE, validator()));
  }

  private static InventoryValidator validator() {
    return cachedValidator.get(() -> new InventoryValidator());
  }
}
