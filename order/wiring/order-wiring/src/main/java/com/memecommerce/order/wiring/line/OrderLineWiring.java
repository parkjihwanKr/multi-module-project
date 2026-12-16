package com.memecommerce.order.wiring.line;

import com.memecommerce.inventory.wiring.export.InventoryExportWiring;
import com.memecommerce.order.app.line.OrderLineApplicationServiceImplV1;
import com.memecommerce.order.infra.ddb.repository.OrderLineDdbAdapterV1;
import com.memecommerce.order.infra.ddb.service.OrderLineServiceImplV1;
import com.memecommerce.order.port.service.OrderLineServiceV1;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class OrderLineWiring {
  private OrderLineWiring() {}
  public static OrderLineServiceV1 service(DynamoDbClient ddb, String orders, String outbox,
      String reservations) {
    return new OrderLineApplicationServiceImplV1(
        new OrderLineServiceImplV1(new OrderLineDdbAdapterV1(
            ddb, orders, outbox, reservations, null, System.getenv("BURST_RESERVATION_TABLE_NAME"))),
        InventoryExportWiring.orderTxnOutboundPort(ddb));
  }
}
