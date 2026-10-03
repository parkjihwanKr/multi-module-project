package com.memecommerce.inventory.adapters.lambda.stream.event;

import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.StreamRecord;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InventoryStockStreamConverterTest {
  @Test void holdConsumeAndExpiryChangesAllGenerateOutboxSignals() {
    for (long[] quantities : List.of(new long[]{3,0,0,3}, new long[]{0,3,0,0}, new long[]{0,3,3,0})) {
      var event = event(image(quantities[0], quantities[1]), image(quantities[2], quantities[3]));
      var messages = InventoryOutboxStreamConverter.toStockChanges(event);
      assertEquals(1, messages.size()); assertEquals("p#BLACK#M", messages.get(0).inventoryId());
      assertEquals("stream-event", messages.get(0).eventId());
      assertTrue(InventoryOutboxStreamConverter.toMessages(event).isEmpty());
    }
  }
  @Test void unchangedCountersDoNotProduceStatusEvents() {
    assertTrue(InventoryOutboxStreamConverter.toStockChanges(event(image(3,0), image(3,0))).isEmpty());
  }
  private static DynamodbEvent event(Map<String, AttributeValue> before, Map<String, AttributeValue> after) {
    var record = new DynamodbEvent.DynamodbStreamRecord(); record.setEventID("stream-event");
    record.setDynamodb(new StreamRecord().withOldImage(before).withNewImage(after));
    var event = new DynamodbEvent(); event.setRecords(List.of(record)); return event;
  }
  private static Map<String, AttributeValue> image(long available, long reserved) {
    return Map.of("productId", new AttributeValue().withS("p#BLACK#M"),
        "availableQty", new AttributeValue().withN(Long.toString(available)),
        "reservedQty", new AttributeValue().withN(Long.toString(reserved)), "updatedAt", new AttributeValue().withN("1000"));
  }
}
