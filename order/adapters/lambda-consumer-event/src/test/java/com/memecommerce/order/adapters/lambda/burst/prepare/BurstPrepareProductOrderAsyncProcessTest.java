package com.memecommerce.order.adapters.lambda.burst.prepare;

import static org.junit.jupiter.api.Assertions.*;

import com.memecommerce.platform.json.JsonMapperFactory;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BurstPrepareProductOrderAsyncProcessTest {
  @Test
  void consumerCreatesOrderReservationAndOutboxAndRedeliveryDoesNotReserveTwice() throws Exception {
    var fixture = new BurstProductOrderFixture(100);
    var response = fixture.handler.handleRequest(BurstProductOrderFixture.event("buyer", UUID.randomUUID().toString(), 2), fixture.context);
    String id = JsonMapperFactory.defaultMapper().readTree(response.getBody()).path("data").path("requestId").asText();
    fixture.drain();
    var status = fixture.queue.getStatus(id, "buyer").orElseThrow();
    assertEquals("SUCCEEDED", status.status());
    assertTrue(fixture.rows.get("orders").containsKey(status.orderId()));
    assertEquals(1, fixture.rows.get("reservations").size());
    assertEquals(1, fixture.rows.get("outbox").size());
    assertEquals(2, fixture.reserved);
    fixture.drain();
    assertEquals(1, fixture.committedOrders);
    assertEquals(2, fixture.reserved);
  }
}
