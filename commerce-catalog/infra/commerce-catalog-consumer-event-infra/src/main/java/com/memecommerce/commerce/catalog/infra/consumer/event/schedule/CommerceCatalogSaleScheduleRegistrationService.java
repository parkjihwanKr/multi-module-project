package com.memecommerce.commerce.catalog.infra.consumer.event.schedule;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.scheduler.SchedulerClient;
import software.amazon.awssdk.services.scheduler.model.ActionAfterCompletion;
import software.amazon.awssdk.services.scheduler.model.ConflictException;
import software.amazon.awssdk.services.scheduler.model.CreateScheduleRequest;
import software.amazon.awssdk.services.scheduler.model.FlexibleTimeWindow;
import software.amazon.awssdk.services.scheduler.model.FlexibleTimeWindowMode;
import software.amazon.awssdk.services.scheduler.model.Target;

/** Registers the start, end and retention-expiry messages after a catalog approval. */
public final class CommerceCatalogSaleScheduleRegistrationService {
  private static final DateTimeFormatter AT_FORMAT =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss").withZone(ZoneOffset.UTC);
  private final SchedulerClient schedulerClient;
  private final ObjectMapper objectMapper;
  private final SqsEventPublisher queuePublisher;
  private final String queueArn;
  private final String queueUrl;
  private final String schedulerRoleArn;
  private final String schedulerGroup;
  private final Clock clock;

  public CommerceCatalogSaleScheduleRegistrationService(
      SchedulerClient schedulerClient, ObjectMapper objectMapper, SqsEventPublisher queuePublisher,
      String queueArn, String queueUrl, String schedulerRoleArn, String schedulerGroup, Clock clock) {
    this.schedulerClient = Objects.requireNonNull(schedulerClient);
    this.objectMapper = Objects.requireNonNull(objectMapper);
    this.queuePublisher = Objects.requireNonNull(queuePublisher);
    this.queueArn = requireText("queueArn", queueArn);
    this.queueUrl = requireText("queueUrl", queueUrl);
    this.schedulerRoleArn = requireText("schedulerRoleArn", schedulerRoleArn);
    this.schedulerGroup = requireText("schedulerGroup", schedulerGroup);
    this.clock = Objects.requireNonNull(clock);
  }

  public void register(
      String sourceType,
      String sourceId,
      Instant saleStartAt,
      Instant saleEndAt,
      String sourceStatus) {
    if (saleStartAt == null || saleEndAt == null || !saleEndAt.isAfter(saleStartAt)) {
      throw new IllegalArgumentException("sale window must have an end after its start");
    }
    Instant now = Instant.now(clock);
    // 상품은 즉시 판매 승인된 경우에도 START에서 재고 상태를 동기화한다.
    if ("PRODUCT".equals(sourceType) || saleStartAt.isAfter(now) || !"ON_SALE".equals(sourceStatus)) {
      registerOrPublish(sourceType, sourceId, "START", saleStartAt, saleEndAt, saleStartAt, now);
    }
    registerOrPublish(sourceType, sourceId, "END", saleStartAt, saleEndAt, saleEndAt, now);
    registerOrPublish(sourceType, sourceId, "DELETE", saleStartAt, saleEndAt,
        saleEndAt.plusSeconds(365L * 24L * 60L * 60L), now);
  }

  private void registerOrPublish(String sourceType, String sourceId, String action,
      Instant saleStartAt, Instant saleEndAt, Instant scheduledAt, Instant now) {
    Map<String, String> message = Map.of(
        "sourceType", sourceType, "sourceId", sourceId, "action", action,
        "saleStartAt", saleStartAt.toString(), "saleEndAt", saleEndAt.toString());
    if (!scheduledAt.isAfter(now)) {
      queuePublisher.publish(queueUrl, message);
      return;
    }
    String input;
    try {
      input = objectMapper.writeValueAsString(message);
    } catch (Exception exception) {
      throw new IllegalStateException("Failed to serialize commerce catalog schedule message", exception);
    }
    String name = "catalog-" + sourceType.toLowerCase() + "-" + sourceId + "-" + action.toLowerCase();
    CreateScheduleRequest request = CreateScheduleRequest.builder()
        .name(name).groupName(schedulerGroup)
        .scheduleExpression("at(" + AT_FORMAT.format(scheduledAt) + ")")
        .scheduleExpressionTimezone("UTC")
        .flexibleTimeWindow(FlexibleTimeWindow.builder().mode(FlexibleTimeWindowMode.OFF).build())
        .actionAfterCompletion(ActionAfterCompletion.DELETE)
        .target(Target.builder().arn(queueArn).roleArn(schedulerRoleArn).input(input).build())
        .build();
    try {
      schedulerClient.createSchedule(request);
    } catch (ConflictException ignored) {
      schedulerClient.deleteSchedule(builder -> builder.name(name).groupName(schedulerGroup));
      schedulerClient.createSchedule(request);
    }
  }

  private static String requireText(String name, String value) {
    if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " must not be blank");
    return value.trim();
  }
}
