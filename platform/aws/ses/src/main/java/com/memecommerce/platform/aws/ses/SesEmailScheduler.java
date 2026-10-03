package com.memecommerce.platform.aws.ses;

import com.memecommerce.common.contract.ValidationAssert;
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
    this.client = ValidationAssert.requireNonNull("client", client);
    this.clock = ValidationAssert.requireNonNull("clock", clock);
    ValidationAssert.requireNonBlank("executionRoleArn", executionRoleArn);
    if (!executionRoleArn.matches("arn:[a-z0-9-]+:iam::[0-9]{12}:role/.+")) {
      throw new IllegalArgumentException("Scheduler 실행 역할 ARN이 올바르지 않습니다.");
    }
    ValidationAssert.requireNonBlank("groupName", groupName);
    if (!groupName.matches("[0-9A-Za-z_.-]{1,64}")) {
      throw new IllegalArgumentException("예약 그룹 이름이 올바르지 않습니다.");
    }
    ValidationAssert.requireNonBlank("deadLetterQueueArn", deadLetterQueueArn);
    String partition = executionRoleArn.split(":")[1];
    if (!deadLetterQueueArn.matches("arn:" + partition + ":sqs:[a-z0-9-]+:[0-9]{12}:[0-9A-Za-z_-]{1,80}")) {
      throw new IllegalArgumentException("DLQ는 같은 AWS 파티션의 Standard SQS 큐 ARN이어야 합니다.");
    }
    this.executionRoleArn = executionRoleArn;
    this.groupName = groupName;
    this.deadLetterQueueArn = deadLetterQueueArn;
    this.targetArn = "arn:" + partition + ":scheduler:::aws-sdk:sesv2:sendEmail";
  }

  public ScheduleEmailResult schedule(ScheduleEmailCommand command) {
    ValidationAssert.requireNonNull("command", command);
    Instant sendAt = command.getSendAt().truncatedTo(ChronoUnit.SECONDS);
    if (!sendAt.isAfter(clock.instant())) {
      throw new IllegalArgumentException("이메일 예약 시각은 현재 시각보다 이후여야 합니다.");
    }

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

    // 3) 등록 예외는 호출자가 재시도 또는 충돌을 판단하도록 전달한다.
    return ScheduleEmailResult.of(client.createSchedule(request).scheduleArn());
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
    if (json == null) throw new IllegalStateException("이메일 예약 입력을 직렬화하지 못했습니다.");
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
      throw new IllegalStateException("예약 멱등성 토큰을 생성하지 못했습니다.", e);
    }
  }
}
