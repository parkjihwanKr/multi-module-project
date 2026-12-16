package com.memecommerce.promotion.app.schedule;

import com.memecommerce.commerce.metric.port.export.service.CommerceMetricQueryOutboundPortV1;
import com.memecommerce.notification.port.export.service.NotificationOutboundPortV1;
import com.memecommerce.notification.port.export.usecase.command.CreateNotificationOutboxCommand;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.promotion.app.schedule.policy.ProcessPromotionSchedulePolicyImplV1;
import com.memecommerce.promotion.contract.app.ProcessPromotionScheduleApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.ProcessPromotionScheduleRequest;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionTargetType;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.query.usecase.GetPromotionListQuery;
import com.memecommerce.promotion.port.schedule.service.PromotionBannerManifestServiceV1;
import com.memecommerce.promotion.port.schedule.service.PromotionScheduleServiceV1;
import com.memecommerce.promotion.port.schedule.usecase.command.RecordPromotionPerformanceCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProcessPromotionScheduleApplicationServiceImplV1
    implements ProcessPromotionScheduleApplicationServiceV1 {

  private final Clock clock;
  private final ProcessPromotionSchedulePolicyImplV1 policy;
  private final PromotionQueryServiceV1 queryService;
  private final PromotionScheduleServiceV1 scheduleService;
  private final OrderOutboundPortV1 orderQueryOutboundPort;
  private final CommerceMetricQueryOutboundPortV1 commerceMetricQueryOutboundPort;
  private final NotificationOutboundPortV1 notificationOutboundPort;
  private final PromotionBannerManifestServiceV1 promotionBannerManifestService;

  @Override
  public void process(ProcessPromotionScheduleRequest request) {
    Promotion promotion = queryService.getById(request.getPromotionId());

    policy.validateProcessScheduler(request, promotion);

    if (request.isStart() && promotion.getPerformanceStartedAt() != null) return;
    if (!request.isStart() && promotion.getPerformanceEndedAt() != null) return;

    Instant capturedAt = Instant.now(clock);
    long viewCount =
        commerceMetricQueryOutboundPort.getViewCount(
            promotion.getTargetType().getCode(), promotion.getTargetId());
    long orderCount = getOrderCount(promotion.getTargetType(), promotion.getTargetId(), capturedAt);

    RecordPromotionPerformanceCommand command =
        RecordPromotionPerformanceCommand.of(promotion.getId(), viewCount, orderCount);

    if (request.isStart()) {
      scheduleService.recordStartPerformance(command);
      publishMainBannerManifest(capturedAt);
      notificationOutboundPort.createOutbox(
          CreateNotificationOutboxCommand.promotionSchedule(
              promotion.getUserSub(),
              promotion.getId(),
              promotion.getTargetType().getCode(),
              promotion.getTargetId(),
              true));
      return;
    }
    scheduleService.recordEndPerformance(command);
    publishMainBannerManifest(capturedAt);
    notificationOutboundPort.createOutbox(
        CreateNotificationOutboxCommand.promotionSchedule(
            promotion.getUserSub(),
            promotion.getId(),
            promotion.getTargetType().getCode(),
            promotion.getTargetId(),
            false));
  }

  private long getOrderCount(PromotionTargetType targetType, String targetId, Instant capturedAt) {
    if (targetType != PromotionTargetType.PRODUCT) {
      return 0L;
    }
    return orderQueryOutboundPort.countPaidByTargetIdUntil(targetId, capturedAt);
  }

  private void publishMainBannerManifest(Instant capturedAt) {
    var banners = java.util.stream.Stream.of(PromotionType.MAIN_BANNER, PromotionType.TIME_SALE)
        .flatMap(type -> queryService.getList(GetPromotionListQuery.of(
            7, null, type.getCode(), PromotionStatus.ACTIVE, capturedAt)).stream())
        .toList();
    promotionBannerManifestService.publish(banners, capturedAt);
  }
}
