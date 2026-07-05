package com.memecommerce.promotion.wiring.query;

import com.memecommerce.commerce.metric.wiring.export.CommerceMetricExportWiring;
import com.memecommerce.promotion.app.query.GetPromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.query.policy.GetPromotionPolicyImplV1;
import com.memecommerce.promotion.contract.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.wiring.query.export.PromotionQueryExportWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import java.time.Clock;

public class PromotionQueryWiring {
  private PromotionQueryWiring(){}
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile GetPromotionApplicationServiceV1 cachedApplicationService;
  private static Clock clock() {
    return UTC_CLOCK;
  }
  public static GetPromotionApplicationServiceV1 applicationService(){
    GetPromotionApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (PromotionQueryWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService = new GetPromotionApplicationServiceImplV1(
            PromotionQueryExportWiring.queryService(),
            new GetPromotionPolicyImplV1(clock()),
            UserExportWiring.useOutboundPort(),
            CommerceMetricExportWiring.commandOutboundPort()
        );
      }
      return cachedApplicationService;
    }
  }
}
