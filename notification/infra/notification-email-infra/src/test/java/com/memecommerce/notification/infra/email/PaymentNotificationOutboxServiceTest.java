package com.memecommerce.notification.infra.email;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import com.memecommerce.notification.infra.email.service.PaymentNotificationOutboxServiceImplV1;
import com.memecommerce.notification.port.email.usecase.request.ConsumePaymentNotificationRequest;
import java.time.*;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
class PaymentNotificationOutboxServiceTest {
  final DynamoDbClient client = mock(DynamoDbClient.class);
  final PaymentNotificationOutboxServiceImplV1 service = new PaymentNotificationOutboxServiceImplV1(client, "outbox", Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
  final ConsumePaymentNotificationRequest request = ConsumePaymentNotificationRequest.of("event", "ORDER_REFUND_COMPLETED", "payment", "order", "user", "12000", "KRW");
  @Test void channelsHaveIndependentStableKeysAndCorrectRouting() {
    service.createInApp(request);
    service.createEmail(request, "member@example.com");
    var captor = ArgumentCaptor.forClass(PutItemRequest.class);
    verify(client, times(2)).putItem(captor.capture());
    var values = captor.getAllValues();
    assertNotEquals(values.get(0).item().get("id"), values.get(1).item().get("id"));
    assertEquals("IN_APP", values.get(0).item().get("channel").s());
    assertEquals("user", values.get(0).item().get("targetKey").s());
    assertEquals("member@example.com", values.get(1).item().get("channelTarget").s());
    assertEquals("attribute_not_exists(id)", values.get(0).conditionExpression());
  }
  @Test void duplicateCompletedOutboxIsNeverReset() {
    when(client.putItem(any(PutItemRequest.class))).thenThrow(ConditionalCheckFailedException.builder().build());
    when(client.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(Map.of(
        "sourceEventId", AttributeValue.fromS("event"), "targetKey", AttributeValue.fromS("user"),
        "channel", AttributeValue.fromS("EMAIL"), "status", AttributeValue.fromS("DONE"))).build());
    assertDoesNotThrow(() -> service.createEmail(request, "changed@example.com"));
    verify(client).getItem(argThat((GetItemRequest r) -> r.consistentRead()));
    verify(client, never()).updateItem(any(UpdateItemRequest.class));
  }
  @Test void collisionForAnotherRecipientFails() {
    when(client.putItem(any(PutItemRequest.class))).thenThrow(ConditionalCheckFailedException.builder().build());
    when(client.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder().item(Map.of(
        "sourceEventId", AttributeValue.fromS("event"), "targetKey", AttributeValue.fromS("other"),
        "channel", AttributeValue.fromS("EMAIL"))).build());
    assertThrows(ConditionalCheckFailedException.class, () -> service.createEmail(request, "member@example.com"));
  }
}
