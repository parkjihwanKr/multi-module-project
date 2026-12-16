package com.memecommerce.platform.aws.ses;

import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.api.exception.GlobalValidationAssert;
import com.memecommerce.platform.json.Jsons;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.scheduler.SchedulerClient;
import software.amazon.awssdk.services.scheduler.model.ActionAfterCompletion;
import software.amazon.awssdk.services.scheduler.model.CreateScheduleRequest;
import software.amazon.awssdk.services.scheduler.model.DeadLetterConfig;
import software.amazon.awssdk.services.scheduler.model.FlexibleTimeWindow;
import software.amazon.awssdk.services.scheduler.model.FlexibleTimeWindowMode;
import software.amazon.awssdk.services.scheduler.model.RetryPolicy;
import software.amazon.awssdk.services.scheduler.model.Target;
import software.amazon.awssdk.services.scheduler.model.GetScheduleRequest;
import software.amazon.awssdk.services.scheduler.model.ResourceNotFoundException;
import software.amazon.awssdk.services.scheduler.model.ConflictException;
import software.amazon.awssdk.core.exception.SdkException;

public final class SesEmailScheduler {
  private static final DateTimeFormatter AT_FORMAT =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss").withZone(ZoneOffset.UTC);

  private final SchedulerClient client;
  private final Clock clock;
  private final String executionRoleArn;
  private final String groupName;
  private final String deadLetterQueueArn;
  private final String targetArn;

  public SesEmailScheduler(SchedulerClient client, Clock clock, String executionRoleArn,
      String groupName, String deadLetterQueueArn) {
    this.client = GlobalValidationAssert.requireNonNull("client", client);
    this.clock = GlobalValidationAssert.requireNonNull("clock", clock);
    GlobalValidationAssert.requireNonBlank("executionRoleArn", executionRoleArn);
    if (!executionRoleArn.matches("arn:[a-z0-9-]+:iam::[0-9]{12}:role/.+")) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "Scheduler 실행 역할 ARN이 올바르지 않습니다.");
    }
    GlobalValidationAssert.requireNonBlank("groupName", groupName);
    if (!groupName.matches("[0-9A-Za-z_.-]{1,64}")) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "예약 그룹 이름이 올바르지 않습니다.");
    }
    GlobalValidationAssert.requireNonBlank("deadLetterQueueArn", deadLetterQueueArn);
    String partition = executionRoleArn.split(":")[1];
    if (!deadLetterQueueArn.matches("arn:" + partition + ":sqs:[a-z0-9-]+:[0-9]{12}:[0-9A-Za-z_-]{1,80}")) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "DLQ는 같은 AWS 파티션의 Standard SQS 큐 ARN이어야 합니다.");
    }
    this.executionRoleArn = executionRoleArn;
    this.groupName = groupName;
    this.deadLetterQueueArn = deadLetterQueueArn;
    this.targetArn = "arn:" + partition + ":scheduler:::aws-sdk:sesv2:sendEmail";
  }

  public ScheduleEmailResult schedule(ScheduleEmailCommand command) {
    return schedule(command, false);
  }

  /** 동일 예약을 확인하여 등록 응답 유실 이후에도 재시도할 수 있다. */
  public ScheduleEmailResult scheduleIfAbsent(ScheduleEmailCommand command) {
    return schedule(command, true);
  }

  private ScheduleEmailResult schedule(ScheduleEmailCommand command, boolean reuseExisting) {
    try {
      return create(command, reuseExisting);
    } catch (ConflictException e) {
      throw new GlobalCustomException(GlobalExceptionCode.EMAIL_SCHEDULE_CONFLICT, e);
    } catch (SdkException e) {
      throw new GlobalCustomException(GlobalExceptionCode.EMAIL_SCHEDULE_FAILED, e);
    }
  }

  private ScheduleEmailResult create(ScheduleEmailCommand command, boolean reuseExisting) {
    GlobalValidationAssert.requireNonNull("command", command);
    Instant sendAt = command.getSendAt().truncatedTo(ChronoUnit.SECONDS);

    // 1) SES API의 PascalCase 계약으로 입력을 직렬화한다.
    String input = emailInput(command.getEmail());
    String expression = "at(" + AT_FORMAT.format(sendAt) + ")";

    // 2) 완료 후 삭제하는 일회성 예약으로 SES를 직접 호출한다.
    CreateScheduleRequest request = CreateScheduleRequest.builder()
        .name(command.getScheduleName())
        .groupName(groupName)
        .clientToken(token(groupName + "\n" + command.getScheduleName() + "\n" + expression + "\n" + input))
        .scheduleExpression(expression)
        .scheduleExpressionTimezone("UTC")
        .flexibleTimeWindow(FlexibleTimeWindow.builder().mode(FlexibleTimeWindowMode.OFF).build())
        .actionAfterCompletion(ActionAfterCompletion.DELETE)
        .target(Target.builder()
            .arn(targetArn)
            .roleArn(executionRoleArn)
            .input(input)
            .retryPolicy(RetryPolicy.builder().maximumRetryAttempts(3)
                .maximumEventAgeInSeconds(3600).build())
            .deadLetterConfig(DeadLetterConfig.builder().arn(deadLetterQueueArn).build())
            .build())
        .build();

    // 3) 등록 응답을 받지 못했더라도 기존 예약 내용이 같으면 재사용한다.
    if (reuseExisting) {
      ScheduleEmailResult existing = getMatchingSchedule(request);
      if (existing != null) return existing;
    }
    if (!sendAt.isAfter(clock.instant())) {
      throw new GlobalCustomException(GlobalExceptionCode.EMAIL_SCHEDULE_EXPIRED,
          "예약 시각이 지났고 기존 예약을 확인할 수 없습니다. 중복 발송을 막기 위해 재등록하지 않습니다.");
    }
    try {
      return ScheduleEmailResult.of(client.createSchedule(request).scheduleArn());
    } catch (ConflictException e) {
      if (reuseExisting) {
        ScheduleEmailResult existing = getMatchingSchedule(request);
        if (existing != null) return existing;
      }
      throw e;
    }
  }

  private ScheduleEmailResult getMatchingSchedule(CreateScheduleRequest expected) {
    try {
      var actual = client.getSchedule(GetScheduleRequest.builder()
          .name(expected.name()).groupName(expected.groupName()).build());
      if (!expected.scheduleExpression().equals(actual.scheduleExpression())
          || !expected.scheduleExpressionTimezone().equals(actual.scheduleExpressionTimezone())
          || !expected.target().equals(actual.target())
          || !expected.flexibleTimeWindow().equals(actual.flexibleTimeWindow())
          || !expected.actionAfterCompletion().equals(actual.actionAfterCompletion())
          || !"ENABLED".equals(actual.stateAsString())) {
        throw new GlobalCustomException(GlobalExceptionCode.EMAIL_SCHEDULE_CONFLICT);
      }
      return ScheduleEmailResult.of(actual.arn());
    } catch (ResourceNotFoundException e) {
      return null;
    }
  }

  private static String emailInput(SendEmailCommand email) {
    Map<String, Object> body = new LinkedHashMap<>();
    if (!email.getTextBody().isBlank()) body.put("Text", content(email.getTextBody()));
    if (!email.getHtmlBody().isBlank()) body.put("Html", content(email.getHtmlBody()));
    Map<String, Object> simple = new LinkedHashMap<>();
    simple.put("Subject", content(email.getSubject()));
    simple.put("Body", body);
    Map<String, Object> input = new LinkedHashMap<>();
    input.put("FromEmailAddress", email.getFromAddress());
    input.put("Destination", Map.of("ToAddresses", List.of(email.getToAddress())));
    input.put("Content", Map.of("Simple", simple));
    String json = Jsons.stringifyOrNull(input);
    if (json == null) throw new GlobalCustomException(GlobalExceptionCode.PLATFORM_SERIALIZATION_ERROR, "이메일 예약 입력을 직렬화하지 못했습니다.");
    return json;
  }

  private static Map<String, String> content(String value) {
    // 순서를 고정하여 동일 요청의 clientToken을 유지한다.
    Map<String, String> content = new LinkedHashMap<>();
    content.put("Charset", StandardCharsets.UTF_8.name());
    content.put("Data", value);
    return content;
  }

  private static String token(String value) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
          .digest(value.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new GlobalCustomException(GlobalExceptionCode.SERVER_ERROR, "예약 멱등성 토큰을 생성하지 못했습니다.", e);
    }
  }
}
