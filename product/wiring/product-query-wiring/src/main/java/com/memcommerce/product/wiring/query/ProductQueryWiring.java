package com.memcommerce.product.wiring.query;

import com.memecommerce.commerce.metric.wiring.export.CommerceMetricExportWiring;
import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.product.app.query.GetProductApplicationServiceImplV1;
import com.memecommerce.product.app.query.policy.GetProductPolicyV1;
import com.memecommerce.product.contract.app.GetProductApplicationServiceV1;
import com.memecommerce.product.wiring.query.infra.ProductQueryInfraWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class ProductQueryWiring {
  private ProductQueryWiring(){}
  private static volatile ProfanityFilter cachedProfanityFilter;
  private static volatile GetProductPolicyV1 cachedGetProductPolicy;
  private static volatile GetProductApplicationServiceV1 cachedApplicationService;
  private static GetProductPolicyV1 queryProductPolicy(ProfanityFilter profanityFilter) {
    GetProductPolicyV1 local = cachedGetProductPolicy;
    if (local != null) return local;

    synchronized (ProductQueryWiring.class) {
      if (cachedGetProductPolicy != null) return cachedGetProductPolicy;
      cachedGetProductPolicy = new GetProductPolicyV1(profanityFilter);
      return cachedGetProductPolicy;
    }
  }

  public static GetProductApplicationServiceV1 applicationService(){
    GetProductApplicationServiceV1 local = cachedApplicationService;
    if (local != null) {
      return local;
    }
    synchronized (ProductQueryWiring.class) {
      if (cachedApplicationService == null) {
        DynamoDbClient dynamoDbClient = ddbClient();
        cachedApplicationService = new GetProductApplicationServiceImplV1(
            ProductQueryInfraWiring.service(dynamoDbClient),
            queryProductPolicy(profanityFilter()),
            UserExportWiring.useOutboundPort(dynamoDbClient),
            CommerceMetricExportWiring.commandOutboundPort(dynamoDbClient),
            CommerceMetricExportWiring.queryOutboundPort(dynamoDbClient)
        );
      }
      return cachedApplicationService;
    }
  }

  private static ProfanityFilter profanityFilter() {
    ProfanityFilter local = cachedProfanityFilter;
    if (local != null) {
      return local;
    }

    synchronized (ProductQueryInfraWiring.class) {
      if (cachedProfanityFilter != null) {
        return cachedProfanityFilter;
      }

      cachedProfanityFilter = ProfanityFilter.defaultFilter();
      return cachedProfanityFilter;
    }
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}
