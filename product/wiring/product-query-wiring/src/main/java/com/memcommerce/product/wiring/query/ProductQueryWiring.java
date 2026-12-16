package com.memcommerce.product.wiring.query;

import com.memecommerce.commerce.metric.wiring.export.CommerceMetricExportWiring;
import com.memecommerce.inventory.wiring.export.InventoryExportWiring;
import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.product.app.query.GetProductApplicationServiceImplV1;
import com.memecommerce.product.app.query.policy.GetProductPolicyV1;
import com.memecommerce.product.contract.app.GetProductApplicationServiceV1;
import com.memecommerce.product.wiring.query.infra.ProductQueryInfraWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class ProductQueryWiring {
  private ProductQueryWiring() {}

  private static final LazyWiring<ProfanityFilter> cachedProfanityFilter =
      new LazyWiring<>(ProductQueryInfraWiring.class);
  private static final LazyWiring<GetProductPolicyV1> cachedGetProductPolicy =
      new LazyWiring<>(ProductQueryWiring.class);
  private static final LazyWiring<GetProductApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(ProductQueryWiring.class);

  private static GetProductPolicyV1 queryProductPolicy(ProfanityFilter profanityFilter) {
    return cachedGetProductPolicy.get(() -> new GetProductPolicyV1(profanityFilter));
  }

  public static GetProductApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new GetProductApplicationServiceImplV1(
              ProductQueryInfraWiring.service(dynamoDbClient),
              queryProductPolicy(profanityFilter()),
              UserExportWiring.useOutboundPort(dynamoDbClient),
              CommerceMetricExportWiring.commandOutboundPort(dynamoDbClient),
              CommerceMetricExportWiring.queryOutboundPort(dynamoDbClient),
              InventoryExportWiring.outboundPort(dynamoDbClient));
        });
  }

  private static ProfanityFilter profanityFilter() {
    return cachedProfanityFilter.get(() -> ProfanityFilter.defaultFilter());
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}
