package com.memecommerce.notification.infra.email;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.memecommerce.notification.infra.email.repository.NotificationEmailDdbAdapterV1;
import com.memecommerce.notification.port.email.usecase.command.EmailDeliveryCommand;
import com.memecommerce.notification.port.email.usecase.request.ConsumeNotificationEmailRequest;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

class NotificationEmailDdbAdapterV1Test {
  private final DynamoDbClient client = mock(DynamoDbClient.class);
  private final NotificationEmailDdbAdapterV1 repository = new NotificationEmailDdbAdapterV1(client, "outbox", "delivery");
  private final Instant now = Instant.parse("2026-10-03T00:00:00Z");
  private EmailDeliveryCommand plan() {
    return EmailDeliveryCommand.of("id-1", "email-fixed", now.plusSeconds(120),
        "receipt@example.com", "customer@example.com", "제목", "본문", false);
  }
  @Test
  void preparesOnlyIfAbsent() {
    repository.prepare(plan(), now);
    var captor = ArgumentCaptor.forClass(PutItemRequest.class);
    verify(client).putItem(captor.capture());
    assertEquals("attribute_not_exists(id)", captor.getValue().conditionExpression());
    assertEquals("PENDING", captor.getValue().item().get("status").s());
    assertEquals("customer@example.com", captor.getValue().item().get("toAddress").s());
  }
  @Test
  void readsEmailOutboxConsistentlyAndParsesEpochMilliseconds() {
    when(client.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(Map.of(
        "id", AttributeValue.fromS("id-1"), "channel", AttributeValue.fromS("EMAIL"),
        "status", AttributeValue.fromS("PENDING"), "channelTarget", AttributeValue.fromS("customer@example.com"),
        "title", AttributeValue.fromS("제목"), "message", AttributeValue.fromS("본문"),
        "scheduledAt", AttributeValue.fromN(Long.toString(now.toEpochMilli())))).build());
    var result = repository.getOutbox(ConsumeNotificationEmailRequest.of("id-1"));
    assertEquals(now, result.getScheduledAt().orElseThrow());
    verify(client).getItem(argThat((GetItemRequest r) -> r.consistentRead() && "outbox".equals(r.tableName())));
  }
  @Test
  void completesDeliveryAndOutboxInOneTransaction() {
    repository.complete(plan(), "schedule-arn", now);
    var captor = ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(client).transactWriteItems(captor.capture());
    var items = captor.getValue().transactItems();
    assertEquals(2, items.size());
    assertEquals("delivery", items.get(0).update().tableName());
    assertEquals("SCHEDULED", items.get(0).update().expressionAttributeValues().get(":scheduled").s());
    assertTrue(items.get(0).update().conditionExpression().contains("scheduleArn = :arn"));
    assertEquals("outbox", items.get(1).update().tableName());
    assertEquals("EMAIL", items.get(1).update().expressionAttributeValues().get(":email").s());
    assertEquals("DONE", items.get(1).update().expressionAttributeValues().get(":done").s());
  }
  @Test
  void wrongChannelAndMissingOutboxFailInsteadOfAcknowledging() {
    when(client.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(Map.of(
        "channel", AttributeValue.fromS("IN_APP"))).build());
    assertThrows(IllegalArgumentException.class, () -> repository.getOutbox(ConsumeNotificationEmailRequest.of("id-1")));
    when(client.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().build());
    assertThrows(IllegalStateException.class, () -> repository.getOutbox(ConsumeNotificationEmailRequest.of("id-1")));
  }
}

