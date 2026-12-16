package com.memecommerce.promotion.adapters.lambda.performance;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.promotion.api.converter.PromotionApiConverter;
import com.memecommerce.promotion.contract.app.ProcessDailyPromotionPerformanceApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.ProcessDailyPromotionPerformanceRequest;
import com.memecommerce.promotion.wiring.performance.PerformancePromotionWiring;
import java.util.Map;
import java.util.Objects;

// Lambda Function Name: process-daily-promotion-performance-adapters
// EventBridge Scheduler Target
public class ProcessDailyPromotionPerformanceHandler
    implements RequestHandler<Map<String, Object>, Void> {

  private final ProcessDailyPromotionPerformanceApplicationServiceV1 applicationService;

  public ProcessDailyPromotionPerformanceHandler() {
    this(PerformancePromotionWiring.processApplicationService());
  }

  public ProcessDailyPromotionPerformanceHandler(
      ProcessDailyPromotionPerformanceApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public Void handleRequest(Map<String, Object> event, Context context) {
    ProcessDailyPromotionPerformanceRequest request =
        PromotionApiConverter.toProcessDailyPerformanceRequest(event);

    applicationService.process(request);
    context
        .getLogger()
        .log(
            "ProcessDailyPromotionPerformanceHandler 프로세스가 성공하였습니다."
                + " promotionId="
                + request.getPromotionId()
                + ", aggregationDate="
                + request.getAggregationDate()
                + "\n");
    return null;
  }
}
