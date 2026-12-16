package com.memecommerce.platform.aws.sqs;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import java.util.Map;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SqsException;

class SqsEventPublisherTest {
  private final SqsClient client = mock(SqsClient.class);
  private final SqsEventPublisher publisher = new SqsEventPublisher(client, new ObjectMapper());

  @Test
  void awsFailureHasCommonCodeAndPreservesCauseForBothPublishModes() {
    var failure = SqsException.builder().statusCode(503).message("private aws detail").build();
    when(client.sendMessage(any(SendMessageRequest.class))).thenThrow(failure);
    for (Runnable action : new Runnable[] {
        () -> publisher.publish("queue", Map.of("id", "1")),
        () -> publisher.publishDelayed("queue", Map.of("id", "1"), 60)}) {
      var exception = assertThrows(GlobalCustomException.class, action::run);
      assertEquals(GlobalExceptionCode.SQS_PUBLISH_FAILED.getErrorCode(), exception.getErrorCode());
      assertEquals(502, exception.getHttpStatus());
      assertSame(failure, exception.getCause());
      assertFalse(exception.getMessage().contains("private aws detail"));
    }
  }

  @Test
  void malformedQueueMessageIsServerFailureWithOriginalCause() {
    var exception = assertThrows(GlobalCustomException.class,
        () -> publisher.parseBody("{invalid", Map.class));
    assertEquals(GlobalExceptionCode.SQS_JSON_PARSE_ERROR.getErrorCode(), exception.getErrorCode());
    assertEquals(500, exception.getHttpStatus());
    assertInstanceOf(JsonProcessingException.class, exception.getCause());
    verifyNoInteractions(client);
  }

  @Test
  void invalidDelayedInputDoesNotReachAws() {
    assertEquals(400, assertThrows(GlobalCustomException.class,
        () -> publisher.publishDelayed("queue.fifo", Map.of("id", "1"), 60)).getHttpStatus());
    assertEquals(400, assertThrows(GlobalCustomException.class,
        () -> publisher.publishDelayed("queue", null, 60)).getHttpStatus());
    verifyNoInteractions(client);
  }
}
