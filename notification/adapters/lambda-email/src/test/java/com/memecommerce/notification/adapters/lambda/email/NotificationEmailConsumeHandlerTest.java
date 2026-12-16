package com.memecommerce.notification.adapters.lambda.email;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.notification.port.email.service.NotificationEmailApplicationServiceV1;
import java.util.List;
import org.junit.jupiter.api.Test;

class NotificationEmailConsumeHandlerTest {
  private final NotificationEmailApplicationServiceV1 service = mock(NotificationEmailApplicationServiceV1.class);
  private final NotificationEmailConsumeHandler handler = new NotificationEmailConsumeHandler(service);
  private SQSEvent.SQSMessage message(String id, String body) {
    var message = new SQSEvent.SQSMessage();
    message.setMessageId(id);
    message.setBody(body);
    return message;
  }
  @Test
  void returnsOnlyFailedRecordsAndContinuesBatch() {
    var event = new SQSEvent();
    event.setRecords(List.of(message("ok", "{\"notificationId\":\"event-1\"}"),
        message("bad-json", "{"), message("aws-fail", "{\"notificationId\":\"event-2\"}"),
        message("later", "{\"notificationId\":\"event-3\"}")));
    doThrow(new IllegalStateException("throttled")).when(service)
        .consume(argThat(r -> "event-2".equals(r.getNotificationId())));
    var result = handler.handleRequest(event, null);
    assertEquals(List.of("bad-json", "aws-fail"), result.getBatchItemFailures().stream()
        .map(f -> f.getItemIdentifier()).toList());
    verify(service).consume(argThat(r -> "event-1".equals(r.getNotificationId())));
    verify(service).consume(argThat(r -> "event-3".equals(r.getNotificationId())));
  }
  @Test
  void rejectsMissingNonStringOrBlankIdentifiers() {
    var event = new SQSEvent();
    event.setRecords(List.of(message("missing", "{}"),
        message("numeric", "{\"notificationId\":42}"),
        message("blank", "{\"notificationId\":\" \"}")));
    assertEquals(3, handler.handleRequest(event, null).getBatchItemFailures().size());
    verifyNoInteractions(service);
  }
  @Test
  void emptyEventSucceedsWithoutCallingApp() {
    assertTrue(handler.handleRequest(null, null).getBatchItemFailures().isEmpty());
    assertTrue(handler.handleRequest(new SQSEvent(), null).getBatchItemFailures().isEmpty());
    verifyNoInteractions(service);
  }
}

