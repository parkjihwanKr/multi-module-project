package com.memecommerce.promotion.app;

import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.notification.port.usecase.command.SendPromotionCommand;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.promotion.app.policy.PromotionPolicies;
import com.memecommerce.promotion.app.support.PromotionTargetResolver;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.domain.exception.PromotionExceptionCode;
import com.memecommerce.promotion.port.app.ProcessPromotionScheduleApplicationServiceV1;
import com.memecommerce.promotion.port.service.PromotionCommandServiceV1;
import com.memecommerce.promotion.port.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.snapshot.PromotionTargetSnapshot;
import com.memecommerce.promotion.port.usecase.command.RecordPromotionPerformanceCommand;
import com.memecommerce.promotion.port.usecase.request.ProcessPromotionScheduleRequest;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProcessPromotionScheduleApplicationServiceImplV1
    implements ProcessPromotionScheduleApplicationServiceV1 {

  private final Clock clock;
  private final PromotionPolicies policies;
  private final PromotionQueryServiceV1 queryService;
  private final PromotionCommandServiceV1 commandService;

  private final PromotionTargetResolver targetResolver;
  private final OrderQueryOutboundPortV1 orderQueryOutboundPort;
  private final NotificationCommandOutboundPortV1 notificationCommandOutboundPort;

  @Override
  public void process(ProcessPromotionScheduleRequest request) {
    Promotion promotion = queryService.getById(request.getPromotionId());

    policies.validateProcessScheduler(request, promotion);

    if (request.isStart() && promotion.getPerformanceStartedAt() != null) return;
    if (!request.isStart() && promotion.getPerformanceEndedAt() != null) return;

    PromotionTargetSnapshot target =
        targetResolver.get(request.getTargetType(), request.getTargetId());
    Instant capturedAt = Instant.now(clock);
    RecordPromotionPerformanceCommand command =
        RecordPromotionPerformanceCommand.of(
            promotion.getId(), target.requireViewCount(),
            getOrderCount(target.getType(), target.getId(), capturedAt));

    if (request.isStart()) {
      commandService.recordStartPerformance(command);
      notificationCommandOutboundPort.sendPromotionStart(
          SendPromotionCommand.started(
              promotion.getUserSub(),
              promotion.getId(),
              target.getType().getCode(),
              target.getId(),
              target.getName()));
      return;
    }

    commandService.recordEndPerformance(command);
    notificationCommandOutboundPort.sendPromotionEnd(
        SendPromotionCommand.ended(
            promotion.getUserSub(),
            promotion.getId(),
            target.getType().getCode(),
            target.getId(),
            target.getName()));
  }

  private long getOrderCount(PromotionTargetType targetType, String targetId, Instant capturedAt) {
    if (targetType != PromotionTargetType.PRODUCT) {
      throw new PromotionCustomException(
          PromotionExceptionCode.INVALID_ARGUMENT,
          targetType.getCode() + " 대상의 주문 집계 OutboundPort가 필요합니다.");
    }
    return orderQueryOutboundPort.countPaidByProductIdUntil(targetId, capturedAt);
  }
}
