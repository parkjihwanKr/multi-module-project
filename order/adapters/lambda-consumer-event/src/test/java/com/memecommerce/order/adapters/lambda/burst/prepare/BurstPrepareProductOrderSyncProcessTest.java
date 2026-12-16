package com.memecommerce.order.adapters.lambda.burst.prepare;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.memecommerce.platform.json.JsonMapperFactory;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BurstPrepareProductOrderSyncProcessTest {
  @Test
  void intakePersistsReceiptAndQueuesWorkBeforeReturningAccepted() throws Exception {
    var fixture = new BurstProductOrderFixture(100);
    var response = fixture.handler.handleRequest(BurstProductOrderFixture.event("buyer", UUID.randomUUID().toString(), 2), fixture.context);
    assertEquals(202, response.getStatusCode());
    String id = JsonMapperFactory.defaultMapper().readTree(response.getBody()).path("data").path("requestId").asText();
    assertFalse(id.isBlank());
    assertEquals("QUEUED", fixture.queue.getStatus(id, "buyer").orElseThrow().status());
    assertEquals(1, fixture.messages.size());
    assertTrue(fixture.rows.get("orders").isEmpty());
    assertEquals(0, fixture.reserved);
    verify(fixture.products).getBurstSalesSnapshot("product-a");
    verifyNoInteractions(fixture.users);
  }

  @Test
  void repeatedIntakeKeyQueuesOnlyOneRequest() {
    var fixture = new BurstProductOrderFixture(100);
    var event = BurstProductOrderFixture.event("buyer", UUID.randomUUID().toString(), 2);
    var first = fixture.handler.handleRequest(event, fixture.context);
    var repeated = fixture.handler.handleRequest(event, fixture.context);
    assertEquals(202, first.getStatusCode());
    assertEquals(202, repeated.getStatusCode());
    assertEquals(1, fixture.rows.get("receipts").size());
    assertEquals(1, fixture.messages.size());
  }

  @Test
  void invalidQuantityIsRejectedBeforeReceiptOrQueueCreation() {
    var fixture = new BurstProductOrderFixture(100);
    assertEquals(400, fixture.handler.handleRequest(BurstProductOrderFixture.event("buyer", UUID.randomUUID().toString(), 0), fixture.context).getStatusCode());
    assertTrue(fixture.rows.get("receipts").isEmpty());
    assertTrue(fixture.messages.isEmpty());
  }
}
