package com.memecommerce.platform.aws.ses;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.scheduler.SchedulerClient;
import software.amazon.awssdk.services.scheduler.model.CreateScheduleRequest;
import software.amazon.awssdk.services.scheduler.model.CreateScheduleResponse;
import software.amazon.awssdk.services.scheduler.model.SchedulerException;
import software.amazon.awssdk.services.scheduler.model.GetScheduleRequest;
import software.amazon.awssdk.services.scheduler.model.GetScheduleResponse;
import software.amazon.awssdk.services.scheduler.model.ResourceNotFoundException;

class SesEmailSchedulerTest {
  private final SchedulerClient client = mock(SchedulerClient.class);
  private final Instant now = Instant.parse("2026-10-03T00:00:00Z");
  private final SesEmailScheduler scheduler = new SesEmailScheduler(client,
      Clock.fixed(now, ZoneOffset.UTC), "arn:aws:iam::123456789012:role/ses-scheduler",
      "notification-email", "arn:aws:sqs:ap-northeast-2:123456789012:email-dlq");

  @Test
  void schedulesSesTargetWithCorrectJsonAndFailurePolicy() throws Exception {
    when(client.createSchedule(any(CreateScheduleRequest.class))).thenReturn(
        CreateScheduleResponse.builder().scheduleArn("schedule-arn").build());
    var email = SendEmailCommand.of("receipt@example.com", "customer@example.com",
        "결제 \"완료\"", "첫 줄\n둘째 줄", "<p>결제 완료</p>");
    var result = scheduler.schedule(ScheduleEmailCommand.of("payment-1",
        Instant.parse("2026-10-03T01:02:03.123Z"), email));
    var captor = ArgumentCaptor.forClass(CreateScheduleRequest.class);
    verify(client).createSchedule(captor.capture());
    var request = captor.getValue();
    assertEquals("payment-1", request.name());
    assertEquals("notification-email", request.groupName());
    assertEquals("at(2026-10-03T01:02:03)", request.scheduleExpression());
    assertEquals("UTC", request.scheduleExpressionTimezone());
    assertEquals("OFF", request.flexibleTimeWindow().modeAsString());
    assertEquals("DELETE", request.actionAfterCompletionAsString());
    assertEquals("arn:aws:scheduler:::aws-sdk:sesv2:sendEmail", request.target().arn());
    assertEquals("arn:aws:iam::123456789012:role/ses-scheduler", request.target().roleArn());
    assertEquals(3, request.target().retryPolicy().maximumRetryAttempts());
    assertEquals(3600, request.target().retryPolicy().maximumEventAgeInSeconds());
    assertEquals("arn:aws:sqs:ap-northeast-2:123456789012:email-dlq", request.target().deadLetterConfig().arn());
    var json = new ObjectMapper().readTree(request.target().input());
    assertEquals("receipt@example.com", json.path("FromEmailAddress").asText());
    assertEquals("customer@example.com", json.path("Destination").path("ToAddresses").get(0).asText());
    var simple = json.path("Content").path("Simple");
    assertEquals("결제 \"완료\"", simple.path("Subject").path("Data").asText());
    assertEquals("UTF-8", simple.path("Subject").path("Charset").asText());
    assertEquals("첫 줄\n둘째 줄", simple.path("Body").path("Text").path("Data").asText());
    assertEquals("<p>결제 완료</p>", simple.path("Body").path("Html").path("Data").asText());
    assertEquals("schedule-arn", result.getScheduleArn());
  }

  @Test
  void retriesUseStableTokensAndAbsentBodiesAreOmitted() throws Exception {
    when(client.createSchedule(any(CreateScheduleRequest.class))).thenReturn(
        CreateScheduleResponse.builder().scheduleArn("schedule-arn").build());
    var email = SendEmailCommand.text("receipt@example.com", "customer@example.com", "제목", "본문");
    var command = ScheduleEmailCommand.of("payment-1", now.plusSeconds(120), email);
    scheduler.schedule(command);
    scheduler.schedule(command);
    scheduler.schedule(ScheduleEmailCommand.of("payment-1", now.plusSeconds(180), email));
    var captor = ArgumentCaptor.forClass(CreateScheduleRequest.class);
    verify(client, times(3)).createSchedule(captor.capture());
    var requests = captor.getAllValues();
    assertEquals(requests.get(0).clientToken(), requests.get(1).clientToken());
    assertNotEquals(requests.get(0).clientToken(), requests.get(2).clientToken());
    assertEquals(64, requests.get(0).clientToken().length());
    var body = new ObjectMapper().readTree(requests.get(0).target().input()).path("Content").path("Simple").path("Body");
    assertTrue(body.has("Text"));
    assertFalse(body.has("Html"));
  }

  @Test
  void invalidInputNeverCallsAws() {
    var email = SendEmailCommand.html("receipt@example.com", "customer@example.com", "제목", "<p>본문</p>");
    assertThrows(GlobalCustomException.class, () -> scheduler.schedule(ScheduleEmailCommand.of("past", now, email)));
    assertThrows(GlobalCustomException.class, () -> ScheduleEmailCommand.of("bad/name", now.plusSeconds(60), email));
    assertThrows(GlobalCustomException.class, () -> SendEmailCommand.text("invalid", "customer@example.com", "제목", "본문"));
    assertThrows(GlobalCustomException.class, () -> SendEmailCommand.of("receipt@example.com", "customer@example.com", "제목", "", ""));
    assertThrows(GlobalCustomException.class, () -> scheduler.schedule(null));
    verifyNoInteractions(client);
  }

  @Test
  void registrationFailurePreservesAwsCause() {
    var failure = SchedulerException.builder().statusCode(429).message("throttled").build();
    when(client.createSchedule(any(CreateScheduleRequest.class))).thenThrow(failure);
    var exception = assertThrows(GlobalCustomException.class, () -> scheduler.schedule(
        ScheduleEmailCommand.of("payment-1", now.plusSeconds(60),
            SendEmailCommand.text("receipt@example.com", "customer@example.com", "제목", "본문"))));
    assertSame(failure, exception.getCause());
    assertEquals(GlobalExceptionCode.EMAIL_SCHEDULE_FAILED.getErrorCode(), exception.getErrorCode());
    assertEquals(502, exception.getHttpStatus());
  }

  @Test
  void reusesMatchingScheduleAfterSendTimeWithoutCreatingAgain() {
    when(client.getSchedule(any(GetScheduleRequest.class)))
        .thenThrow(ResourceNotFoundException.builder().message("missing").build());
    when(client.createSchedule(any(CreateScheduleRequest.class)))
        .thenReturn(CreateScheduleResponse.builder().scheduleArn("schedule-arn").build());
    var command = ScheduleEmailCommand.of("payment-1", now.plusSeconds(120),
        SendEmailCommand.text("receipt@example.com", "customer@example.com", "제목", "본문"));
    scheduler.scheduleIfAbsent(command);
    var captor = ArgumentCaptor.forClass(CreateScheduleRequest.class);
    verify(client).createSchedule(captor.capture());
    var original = captor.getValue();
    when(client.getSchedule(any(GetScheduleRequest.class))).thenReturn(GetScheduleResponse.builder()
        .arn("schedule-arn").scheduleExpression(original.scheduleExpression())
        .scheduleExpressionTimezone(original.scheduleExpressionTimezone()).target(original.target())
        .flexibleTimeWindow(original.flexibleTimeWindow())
        .actionAfterCompletion(original.actionAfterCompletion()).state("ENABLED").build());
    var later = new SesEmailScheduler(client, Clock.fixed(now.plusSeconds(500), ZoneOffset.UTC),
        "arn:aws:iam::123456789012:role/ses-scheduler", "notification-email",
        "arn:aws:sqs:ap-northeast-2:123456789012:email-dlq");
    assertEquals("schedule-arn", later.scheduleIfAbsent(command).getScheduleArn());
    verify(client, times(1)).createSchedule(any(CreateScheduleRequest.class));
  }

  @Test
  void expiredMissingScheduleIsNotRecreated() {
    when(client.getSchedule(any(GetScheduleRequest.class)))
        .thenThrow(ResourceNotFoundException.builder().message("missing").build());
    assertThrows(GlobalCustomException.class, () -> scheduler.scheduleIfAbsent(
        ScheduleEmailCommand.of("past", now.minusSeconds(60),
            SendEmailCommand.text("receipt@example.com", "customer@example.com", "제목", "본문"))));
    verify(client, never()).createSchedule(any(CreateScheduleRequest.class));
  }

  @Test
  void conflictingExistingScheduleIsNotAcknowledged() {
    when(client.getSchedule(any(GetScheduleRequest.class)))
        .thenReturn(GetScheduleResponse.builder().scheduleExpression("at(2026-10-04T00:00:00)").build());
    assertThrows(GlobalCustomException.class, () -> scheduler.scheduleIfAbsent(
        ScheduleEmailCommand.of("payment-1", now.plusSeconds(120),
            SendEmailCommand.text("receipt@example.com", "customer@example.com", "제목", "본문"))));
    verify(client, never()).createSchedule(any(CreateScheduleRequest.class));
  }
}
