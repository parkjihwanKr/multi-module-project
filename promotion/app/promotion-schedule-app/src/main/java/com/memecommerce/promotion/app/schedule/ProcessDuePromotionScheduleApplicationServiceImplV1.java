package com.memecommerce.promotion.app.schedule;

import com.memecommerce.promotion.contract.app.ProcessDuePromotionScheduleApplicationServiceV1;
import com.memecommerce.promotion.contract.app.ProcessPromotionScheduleApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.ProcessPromotionScheduleRequest;
import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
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

  @Override
  public void processDue() {
    Instant now = Instant.now(clock);
    List<RuntimeException> failures = new ArrayList<>();

    processTargets(queryService.getScheduleStartTargets(now), START, failures);
    processTargets(queryService.getScheduleEndTargets(now), END, failures);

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
}
