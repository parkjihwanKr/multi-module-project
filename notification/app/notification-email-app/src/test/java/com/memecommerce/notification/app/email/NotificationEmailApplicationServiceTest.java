package com.memecommerce.notification.app.email;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.memecommerce.notification.port.email.service.NotificationEmailScheduleServiceV1;
import com.memecommerce.notification.port.email.service.NotificationEmailServiceV1;
import com.memecommerce.notification.port.email.usecase.command.EmailDeliveryCommand;
import com.memecommerce.notification.port.email.usecase.request.ConsumeNotificationEmailRequest;
import com.memecommerce.notification.port.email.usecase.snapshot.EmailNotificationSnapshot;
import java.time.*;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class NotificationEmailApplicationServiceTest {
  private final NotificationEmailServiceV1 repository = mock(NotificationEmailServiceV1.class);
  private final NotificationEmailScheduleServiceV1 scheduler = mock(
      NotificationEmailScheduleServiceV1.class);
  private final Instant now = Instant.parse("2026-10-03T00:00:00Z");
  private final NotificationEmailApplicationServiceImplV1 service = new NotificationEmailApplicationServiceImplV1(
      Clock.fixed(now, ZoneOffset.UTC), repository, scheduler, "receipt@example.com");
  private final ConsumeNotificationEmailRequest request = ConsumeNotificationEmailRequest.of("event-1");

  private EmailDeliveryCommand plan(boolean scheduled) {
    return EmailDeliveryCommand.of("event-1", "email-fixed", now.plusSeconds(120),
        "receipt@example.com", "customer@example.com", "결제 완료", "결제 완료 본문", scheduled);
  }

  @Test
  void preparesImmutablePlanAndCompletesAfterScheduleAcceptance() {
    when(repository.getPlan(request)).thenReturn(Optional.empty());
    when(repository.getOutbox(request)).thenReturn(EmailNotificationSnapshot.of(
        "event-1", "customer@example.com", "결제 완료", "본문", Optional.empty()));
    when(repository.prepare(any())).thenAnswer(i -> i.getArgument(0));
    when(scheduler.schedule(any())).thenReturn("schedule-arn");
    service.consume(request);
    var captor = ArgumentCaptor.forClass(EmailDeliveryCommand.class);
    verify(repository).prepare(captor.capture());
    var plan = captor.getValue();
    assertEquals(now.plusSeconds(120), plan.getSendAt());
    assertTrue(plan.getScheduleName().matches("email-[0-9a-f]{58}"));
    assertEquals("receipt@example.com", plan.getFromAddress());
    assertEquals("customer@example.com", plan.getToAddress());
    var order = inOrder(scheduler, repository);
    order.verify(scheduler).schedule(plan);
    order.verify(repository).complete(plan, "schedule-arn");
  }

  @Test
  void scheduledDuplicateDoesNotCallSchedulerEvenAfterAutoDeletion() {
    when(repository.getPlan(request)).thenReturn(Optional.of(plan(true)));
    service.consume(request);
    verifyNoInteractions(scheduler);
    verify(repository, never()).getOutbox(any());
    verify(repository, never()).complete(any(), anyString());
  }

  @Test
  void retryKeepsStoredRecipientBodyAndTime() {
    var stored = plan(false);
    when(repository.getPlan(request)).thenReturn(Optional.of(stored));
    when(scheduler.schedule(stored)).thenReturn("schedule-arn");
    service.consume(request);
    verify(repository, never()).prepare(any());
    verify(repository, never()).getOutbox(any());
    verify(repository).complete(stored, "schedule-arn");
  }

  @Test
  void schedulerFailureDoesNotMarkOutboxFailedOrComplete() {
    when(repository.getPlan(request)).thenReturn(Optional.of(plan(false)));
    when(scheduler.schedule(any())).thenThrow(new IllegalStateException("retry"));
    assertThrows(IllegalStateException.class, () -> service.consume(request));
    verify(repository, never()).complete(any(), anyString());
  }

  @Test
  void completionFailureIsRetriedUsingSamePlan() {
    var stored = plan(false);
    when(repository.getPlan(request)).thenReturn(Optional.of(stored));
    when(scheduler.schedule(stored)).thenReturn("schedule-arn");
    doThrow(new IllegalStateException("ddb timeout")).doNothing()
        .when(repository).complete(stored, "schedule-arn");
    assertThrows(IllegalStateException.class, () -> service.consume(request));
    service.consume(request);
    verify(scheduler, times(2)).schedule(stored);
    verify(repository, times(2)).complete(stored, "schedule-arn");
  }

  @Test
  void honorsExplicitFutureSchedule() {
    when(repository.getPlan(request)).thenReturn(Optional.empty());
    Instant future = now.plusSeconds(7200);
    when(repository.getOutbox(request)).thenReturn(EmailNotificationSnapshot.of(
        "event-1", "customer@example.com", "결제 완료", "본문", Optional.of(future)));
    when(repository.prepare(any())).thenAnswer(i -> i.getArgument(0));
    when(scheduler.schedule(any())).thenReturn("schedule-arn");
    service.consume(request);
    verify(repository).prepare(argThat(p -> future.equals(p.getSendAt())));
  }
}

