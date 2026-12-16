package com.memecommerce.notification.infra.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.memecommerce.notification.domain.entity.Notification;
import com.memecommerce.notification.domain.entity.NotificationAudienceType;
import com.memecommerce.notification.domain.entity.NotificationChannel;
import com.memecommerce.notification.domain.entity.NotificationStatus;
import com.memecommerce.notification.infra.validator.NotificationValidator;
import java.time.Instant;
import java.util.HashSet;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

class NotificationAtomicRepositoryImplV1Test {
  private final DynamoDbClient client = mock(DynamoDbClient.class);
  private final NotificationAtomicRepositoryImplV1 adapter =
      new NotificationAtomicRepositoryImplV1(client, "notifications", new NotificationValidator());

  @Test
  void creationUsesEveryDeclaredAliasAndPreventsOverwritingAnExistingId() {
    adapter.create(notification());
    var capture = ArgumentCaptor.forClass(PutItemRequest.class);
    verify(client).putItem(capture.capture());
    var request = capture.getValue();
    var aliases = new HashSet<String>();
    var matcher = Pattern.compile("#[A-Za-z0-9_]+").matcher(request.conditionExpression());
    while (matcher.find()) aliases.add(matcher.group());

    assertEquals(aliases, request.expressionAttributeNames().keySet());
    assertEquals("attribute_not_exists(#id)", request.conditionExpression());
    assertEquals(Map.of("#id", "id"), request.expressionAttributeNames());
    assertEquals("notifications", request.tableName());
    assertEquals("notification-1", request.item().get("id").s());
    assertEquals("PRODUCT_DRAFT_CREATED", request.item().get("eventType").s());
  }

  @Test
  void duplicateIdFailureIsPropagatedWithoutAnUnconditionalWrite() {
    var duplicate = ConditionalCheckFailedException.builder().message("duplicate").build();
    when(client.putItem(any(PutItemRequest.class))).thenThrow(duplicate);
    assertSame(
        duplicate,
        assertThrows(ConditionalCheckFailedException.class, () -> adapter.create(notification())));
    verify(client, times(1)).putItem(any(PutItemRequest.class));
  }

  private Notification notification() {
    Instant now = Instant.parse("2026-10-19T07:58:57Z");
    return Notification.builder()
        .id("notification-1")
        .targetKey("USER#seller")
        .title("상품 초안 등록 완료")
        .message("상품 초안이 등록되었습니다.")
        .eventType("PRODUCT_DRAFT_CREATED")
        .status(NotificationStatus.PENDING)
        .audienceType(NotificationAudienceType.USER)
        .channel(NotificationChannel.IN_APP)
        .createdAt(now)
        .updatedAt(now)
        .ver(1L)
        .build();
  }
}
