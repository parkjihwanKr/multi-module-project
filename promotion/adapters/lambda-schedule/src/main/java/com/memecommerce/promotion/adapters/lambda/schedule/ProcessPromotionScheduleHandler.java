package com.memecommerce.promotion.adapters.lambda.schedule;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.promotion.contract.app.ProcessDuePromotionScheduleApplicationServiceV1;
import com.memecommerce.promotion.contract.app.ProcessPromotionScheduleApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.request.ProcessPromotionScheduleRequest;
import com.memecommerce.promotion.wiring.schedule.PromotionScheduleWiring;
import java.util.Map;

// Lambda Function Name: process-promotion-schedule-adapters
// EventBridge Scheduler Target
public class ProcessPromotionScheduleHandler implements RequestHandler<Map<String, Object>, Void> {

  private static final String DUE_PROCESS = "DUE_PROMOTION_SCHEDULE";

  private final ProcessPromotionScheduleApplicationServiceV1 applicationService;
  private final ProcessDuePromotionScheduleApplicationServiceV1 dueApplicationService;

  public ProcessPromotionScheduleHandler() {
    this(
        PromotionScheduleWiring.scheduleApplicationService(),
        PromotionScheduleWiring.dueScheduleApplicationService());
  }

  public ProcessPromotionScheduleHandler(
      ProcessPromotionScheduleApplicationServiceV1 applicationService,
      ProcessDuePromotionScheduleApplicationServiceV1 dueApplicationService) {
    this.applicationService = applicationService;
    this.dueApplicationService = dueApplicationService;
  }

  @Override
  public Void handleRequest(Map<String, Object> event, Context context) {
    if (isDueScheduleEvent(event)) {
      dueApplicationService.processDue();
      context.getLogger().log("[promotion-schedule] due schedule completed\n");
      return null;
    }

    ProcessPromotionScheduleRequest request = toRequest(event);
    applicationService.process(request);
    context
        .getLogger()
        .log(
            "[promotion-schedule] process completed. process="
                + request.getProcess()
                + ", promotionId="
                + request.getPromotionId()
                + "\n");
    return null;
  }

  private static boolean isDueScheduleEvent(Map<String, Object> event) {
    if (event == null || event.isEmpty()) return true;
    String process = stringValue(event.get("process"));
    return DUE_PROCESS.equals(process) || isBlank(stringValue(event.get("promotionId")));
  }

  private static ProcessPromotionScheduleRequest toRequest(Map<String, Object> event) {
    String process = stringValue(event.get("process"));
    String promotionId = stringValue(event.get("promotionId"));
    String targetType = stringValue(event.get("targetType"));
    String targetId = stringValue(event.get("targetId"));
    if (isBlank(targetId)) {
      targetId = stringValue(event.get("productId"));
    }
    return ProcessPromotionScheduleRequest.of(process, promotionId, targetType, targetId);
  }

  private static String stringValue(Object value) {
    if (value == null) return null;
    String text = String.valueOf(value).trim();
    return text.isEmpty() ? null : text;
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }
}
