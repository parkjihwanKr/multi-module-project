package com.memecommerce.product.infra.stream.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.product.infra.stream.event.repository.ProductSaleScheduleDdbAdapterV1;
import com.memecommerce.product.port.stream.event.service.ProductSaleScheduleRegistrationServiceV1;
import com.memecommerce.product.port.stream.event.usecase.command.ProductSaleScheduleQueueMessage;
import com.memecommerce.product.port.stream.event.usecase.command.RegisterProductSaleScheduleCommand;
import com.memecommerce.product.port.stream.event.usecase.result.ProductSaleScheduleWindow;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import software.amazon.awssdk.services.scheduler.SchedulerClient;
import software.amazon.awssdk.services.scheduler.model.ActionAfterCompletion;
import software.amazon.awssdk.services.scheduler.model.ConflictException;
import software.amazon.awssdk.services.scheduler.model.CreateScheduleRequest;
import software.amazon.awssdk.services.scheduler.model.FlexibleTimeWindow;
import software.amazon.awssdk.services.scheduler.model.FlexibleTimeWindowMode;
import software.amazon.awssdk.services.scheduler.model.Target;

public final class ProductSaleScheduleRegistrationServiceImplV1
    implements ProductSaleScheduleRegistrationServiceV1 {
  private static final DateTimeFormatter AT_FORMAT =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss").withZone(ZoneOffset.UTC);

  private final ProductSaleScheduleDdbAdapterV1 saleScheduleDdbAdapter;
  private final SchedulerClient schedulerClient;
  private final ObjectMapper objectMapper;
  private final SqsEventPublisher queuePublisher;
  private final String queueArn;
  private final String queueUrl;
  private final String roleArn;
  private final String groupName;
  private final Clock clock;

  public ProductSaleScheduleRegistrationServiceImplV1(
      ProductSaleScheduleDdbAdapterV1 saleScheduleDdbAdapter,
      SchedulerClient schedulerClient,
      ObjectMapper objectMapper,
      SqsEventPublisher queuePublisher,
      String queueArn,
      String queueUrl,
      String roleArn,
      String groupName,
      Clock clock) {
    this.saleScheduleDdbAdapter = Objects.requireNonNull(saleScheduleDdbAdapter);
    this.schedulerClient = Objects.requireNonNull(schedulerClient);
    this.objectMapper = Objects.requireNonNull(objectMapper);
    this.queuePublisher = Objects.requireNonNull(queuePublisher);
    this.queueArn = requireNonBlank("queueArn", queueArn);
    this.queueUrl = requireNonBlank("queueUrl", queueUrl);
    this.roleArn = requireNonBlank("roleArn", roleArn);
    this.groupName = requireNonBlank("groupName", groupName);
    this.clock = Objects.requireNonNull(clock);
  }

  @Override
  public void register(RegisterProductSaleScheduleCommand command) {
    ProductSaleScheduleWindow saleWindow = saleScheduleDdbAdapter
        .getSaleWindow(command.getProductId())
        .orElse(null);
    if (saleWindow == null) return;

    Instant saleStartAt = saleWindow.saleStartAt();
    Instant saleEndAt = saleWindow.saleEndAt();

    Instant now = Instant.now(clock);
    if (saleStartAt.isAfter(now)) {
      createOrReplace(command.getProductId(), "START", saleStartAt, saleEndAt);
    } else if (saleEndAt.isAfter(now)) {
      publishImmediately(command.getProductId(), "START", saleStartAt, saleEndAt);
    }
    if (saleEndAt.isAfter(now)) {
      createOrReplace(command.getProductId(), "END", saleStartAt, saleEndAt);
    } else {
      publishImmediately(command.getProductId(), "END", saleStartAt, saleEndAt);
    }
  }

  private void publishImmediately(
      String productId, String action, Instant saleStartAt, Instant saleEndAt) {
    queuePublisher.publish(
        queueUrl, ProductSaleScheduleQueueMessage.of(productId, action, saleStartAt, saleEndAt));
  }

  private void createOrReplace(String productId, String action, Instant saleStartAt, Instant saleEndAt) {
    Instant scheduledAt = "START".equals(action) ? saleStartAt : saleEndAt;
    String scheduleName = "product-" + productId + "-sale-" + action.toLowerCase();
    String input;
    try {
      input = objectMapper.writeValueAsString(
          ProductSaleScheduleQueueMessage.of(productId, action, saleStartAt, saleEndAt));
    } catch (Exception e) {
      throw new IllegalStateException("Failed to serialize product sale schedule message", e);
    }

    CreateScheduleRequest request = CreateScheduleRequest.builder()
        .name(scheduleName)
        .groupName(groupName)
        .scheduleExpression("at(" + AT_FORMAT.format(scheduledAt) + ")")
        .flexibleTimeWindow(FlexibleTimeWindow.builder().mode(FlexibleTimeWindowMode.OFF).build())
        .actionAfterCompletion(ActionAfterCompletion.DELETE)
        .target(Target.builder().arn(queueArn).roleArn(roleArn).input(input).build())
        .build();
    try {
      schedulerClient.createSchedule(request);
    } catch (ConflictException ignored) {
      schedulerClient.deleteSchedule(builder -> builder.name(scheduleName).groupName(groupName));
      schedulerClient.createSchedule(request);
    }
  }

  private static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value.trim();
  }
}
