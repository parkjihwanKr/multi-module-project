package com.memecommerce.notification.adapters.lambda.stream;

import static org.junit.jupiter.api.Assertions.*;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.StreamRecord;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NotificationEmailStreamRoutingTest {
  @Test
  void enabledEmailRoutingLeavesInAppWithExistingConsumer() {
    var event = new DynamodbEvent();
    event.setRecords(List.of(record("email-1", "EMAIL"), record("app-1", "IN_APP")));
    assertEquals(List.of("app-1"), NotificationOutboxStreamCommandConverter.toCommand(event, true).getNotificationIds());
    assertEquals(List.of("email-1", "app-1"), NotificationOutboxStreamCommandConverter.toCommand(event, false).getNotificationIds());
  }
  private DynamodbEvent.DynamodbStreamRecord record(String id, String channel) {
    var record = new DynamodbEvent.DynamodbStreamRecord();
    record.setEventName("INSERT");
    var stream = new StreamRecord();
    stream.setNewImage(Map.of("id", new AttributeValue().withS(id),
        "channel", new AttributeValue().withS(channel), "status", new AttributeValue().withS("PENDING")));
    record.setDynamodb(stream);
    return record;
  }
}
