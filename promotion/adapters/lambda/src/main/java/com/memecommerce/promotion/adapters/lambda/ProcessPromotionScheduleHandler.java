package com.memecommerce.promotion.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.platform.wiring.PlatformWiring;
import com.memecommerce.promotion.api.converter.PromotionApiConverter;
import com.memecommerce.promotion.port.app.ProcessPromotionScheduleApplicationServiceV1;
import com.memecommerce.promotion.port.usecase.request.ProcessPromotionScheduleRequest;
import java.util.Map;

// Lambda Function Name: process-promotion-schedule-adapters
// EventBridge Scheduler Target
public class ProcessPromotionScheduleHandler
    implements RequestHandler<Map<String, Object>, Void> {

  private final ProcessPromotionScheduleApplicationServiceV1 applicationService;

//  public ProcessPromotionScheduleHandler() {
//    this(PlatformWiring.processPromotionScheduleApplicationService());
//  }

  public ProcessPromotionScheduleHandler(
      ProcessPromotionScheduleApplicationServiceV1 applicationService) {
    this.applicationService = applicationService;
  }

  @Override
  public Void handleRequest(Map<String, Object> event, Context context) {
    ProcessPromotionScheduleRequest request =
        PromotionApiConverter.toProcessScheduleRequest(event);
    applicationService.process(request);
    context.getLogger().log(
        "ProcessPromotionScheduleHandler 프로세스가 성공하였습니다. process=" + request.getProcess()
            + ", promotionId=" + request.getPromotionId() + "\n");
    return null;
  }
}
