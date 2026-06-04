package com.memecommerce.promotion.infra.service;

import com.memecommerce.platform.aws.scheduler.SchedulerClients;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.service.PromotionSchedulerServiceV1;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.scheduler.model.CreateScheduleRequest;
import software.amazon.awssdk.services.scheduler.model.FlexibleTimeWindow;
import software.amazon.awssdk.services.scheduler.model.FlexibleTimeWindowMode;
import software.amazon.awssdk.services.scheduler.model.Target;
import software.amazon.awssdk.services.scheduler.SchedulerClient;
import software.amazon.awssdk.services.scheduler.model.ActionAfterCompletion;

@RequiredArgsConstructor
public class PromotionSchedulerServiceImplV1 implements PromotionSchedulerServiceV1 {
  private static final String SCHEDULE_GROUP_NAME = "promotion";
  private static final String START_PROCESS = "PROMOTION_START";
  private static final String END_PROCESS = "PROMOTION_END";

  private final SchedulerClient schedulerClient;
  private final String targetLambdaArn;
  private final String schedulerRoleArn;

  @Override
  public void schedule(Promotion promotion){
    createPromotionSchedule(
        scheduleName(START_PROCESS, promotion.getId()),
        promotion.getStartAt(),
        promotionPayload(START_PROCESS, promotion));

    // 2) 프로모션 종료 스케줄 등록
    createPromotionSchedule(
        scheduleName(END_PROCESS, promotion.getId()),
        promotion.getEndAt(),
        promotionPayload(END_PROCESS, promotion));
  }

  private void createPromotionSchedule(String scheduleName, Instant fireAt, String payload) {
    // 1) Scheduler Target 생성
    Target target =
        Target.builder()
            .arn(targetLambdaArn)
            .roleArn(schedulerRoleArn)
            .input(payload)
            .build();

    // 2) 1회성 at 스케줄 생성
    CreateScheduleRequest request =
        CreateScheduleRequest.builder()
            .name(scheduleName)
            .groupName(SCHEDULE_GROUP_NAME)
            .scheduleExpression(toAtExpression(fireAt))
            .flexibleTimeWindow(
                FlexibleTimeWindow.builder()
                    .mode(FlexibleTimeWindowMode.OFF)
                    .build())
            .target(target)
            .actionAfterCompletion(ActionAfterCompletion.DELETE)
            .build();

    // 3) EventBridge Scheduler 스케줄 등록
    schedulerClient.createSchedule(request);
  }

  private String scheduleName(String process, String promotionId) {
    // 1) 프로모션 스케줄명 생성
    return process.toLowerCase() + "-" + promotionId;
  }

  private String toAtExpression(Instant instant) {
    // 1) EventBridge Scheduler at 표현식으로 변환
    String utcDateTime =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
            .withZone(ZoneOffset.UTC)
            .format(instant);

    // 2) 1회성 실행 표현식 반환
    return "at(" + utcDateTime + ")";
  }

  private String promotionPayload(String process, Promotion promotion) {
    // 1) Scheduler가 Lambda로 전달할 payload 생성
    return """
        {
          "process": "%s",
          "promotionId": "%s",
          "targetType": "%s",
          "targetId": "%s",
          "scheduledAt": "%s"
        }
        """
        .formatted(
            process,
            promotion.getId(),
            promotion.getTargetType().getCode(),
            promotion.getTargetId(),
            START_PROCESS.equals(process) ? promotion.getStartAt() : promotion.getEndAt());
  }
}
