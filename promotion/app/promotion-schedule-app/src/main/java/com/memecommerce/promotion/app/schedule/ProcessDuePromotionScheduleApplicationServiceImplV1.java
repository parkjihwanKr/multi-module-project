package com.memecommerce.promotion.app.schedule;

import com.memecommerce.promotion.contract.app.ProcessDuePromotionScheduleApplicationServiceV1;
import com.memecommerce.promotion.contract.app.ProcessPromotionScheduleApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.ProcessPromotionScheduleRequest;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;
import com.memecommerce.promotion.domain.entity.PromotionType;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import com.memecommerce.promotion.port.query.usecase.GetPromotionListQuery;
import com.memecommerce.promotion.port.schedule.service.PromotionBannerManifestServiceV1;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProcessDuePromotionScheduleApplicationServiceImplV1
    implements ProcessDuePromotionScheduleApplicationServiceV1 {

  private static final String START = "PROMOTION_START";
  private static final String END = "PROMOTION_END";

  private final Clock clock;
  private final PromotionQueryServiceV1 queryService;
  private final ProcessPromotionScheduleApplicationServiceV1 scheduleApplicationService;
  private final PromotionBannerManifestServiceV1 promotionBannerManifestService;

  @Override
  public void processDue() {
    Instant now = Instant.now(clock);
    List<RuntimeException> failures = new ArrayList<>();

    processTargets(queryService.getScheduleStartTargets(now), START, failures);
    processTargets(queryService.getScheduleEndTargets(now), END, failures);

    publishMainBannerManifest(now);

    if (!failures.isEmpty()) {
      IllegalStateException exception =
          new IllegalStateException(
              "Due promotion schedule processing failed. count=" + failures.size());
      failures.forEach(exception::addSuppressed);
      throw exception;
    }
  }

  private void processTargets(
      List<Promotion> promotions,
      String process,
      List<RuntimeException> failures) {
    for (Promotion promotion : promotions) {
      try {
        scheduleApplicationService.process(
            ProcessPromotionScheduleRequest.of(
                process,
                promotion.getId(),
                promotion.getTargetType().getCode(),
                promotion.getTargetId()));
      } catch (RuntimeException e) {
        failures.add(e);
      }
    }
  }

  private void publishMainBannerManifest(Instant now) {
    var banners = java.util.stream.Stream.of(PromotionType.MAIN_BANNER, PromotionType.TIME_SALE)
        .flatMap(type -> queryService.getList(GetPromotionListQuery.of(
            7, null, type.getCode(), PromotionStatus.ACTIVE, now)).stream())
        .toList();
    promotionBannerManifestService.publish(banners, now);
  }
}
