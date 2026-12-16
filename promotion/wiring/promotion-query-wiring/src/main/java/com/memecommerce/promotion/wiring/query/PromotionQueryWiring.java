package com.memecommerce.promotion.wiring.query;

import com.memecommerce.commerce.metric.wiring.export.CommerceMetricExportWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.promotion.app.query.GetPromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.query.policy.GetPromotionPolicyImplV1;
import com.memecommerce.promotion.contract.app.GetPromotionApplicationServiceV1;
import com.memecommerce.promotion.wiring.query.export.PromotionQueryExportWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PromotionQueryWiring {
  private PromotionQueryWiring() {}

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<GetPromotionApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(PromotionQueryWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static GetPromotionApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new GetPromotionApplicationServiceImplV1(
              PromotionQueryExportWiring.queryService(dynamoDbClient),
              new GetPromotionPolicyImplV1(clock()),
              UserExportWiring.useOutboundPort(dynamoDbClient),
              CommerceMetricExportWiring.commandOutboundPort(dynamoDbClient));
        });
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}
