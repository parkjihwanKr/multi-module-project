package com.memecommerce.commerce.catalog.wiring;

import com.memecommerce.commerce.catalog.app.CommerceCatalogApplicationServiceImplV1;
import com.memecommerce.commerce.catalog.app.GetFeaturedCommerceCatalogPage;
import com.memecommerce.commerce.catalog.app.MarkCommerceCatalogPolicyViolationApplicationServiceImplV1;
import com.memecommerce.commerce.catalog.app.policy.CatalogPolicies;
import com.memecommerce.commerce.catalog.infra.repository.CommerceCatalogQueryRepositoryImplV1;
import com.memecommerce.commerce.catalog.infra.repository.CommerceCatalogModerationDdbAdapterV1;
import com.memecommerce.commerce.catalog.infra.service.CommerceCatalogModerationServiceImplV1;
import com.memecommerce.commerce.catalog.infra.service.CommerceCatalogQueryServiceImplV1;
import com.memecommerce.commerce.catalog.infra.validator.CommerceCatalogValidator;
import com.memecommerce.commerce.catalog.port.app.CommerceCatalogApplicationServiceV1;
import com.memecommerce.commerce.catalog.port.app.MarkCommerceCatalogPolicyViolationApplicationServiceV1;
import com.memecommerce.commerce.catalog.port.repository.CommerceCatalogQueryRepositoryV1;
import com.memecommerce.commerce.catalog.port.service.CommerceCatalogQueryServiceV1;
import com.memecommerce.commerce.metric.wiring.export.CommerceMetricExportWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.wiring.LazyWiring;
import com.memecommerce.promotion.wiring.query.export.PromotionQueryExportWiring;
import java.util.Optional;
import java.time.Clock;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CatalogWiring {
  private CatalogWiring(){}
  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("CATALOG_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ENV_TABLE")))
          .orElse("memeowhub-catalog");
  private static final LazyWiring<CatalogPolicies> cachedPolicies =
      new LazyWiring<>(CatalogWiring.class);
  private static final LazyWiring<CommerceCatalogApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(CatalogWiring.class);
  private static final LazyWiring<CommerceCatalogQueryServiceV1> cachedQueryService =
      new LazyWiring<>(CatalogWiring.class);
  private static final LazyWiring<CommerceCatalogQueryRepositoryV1> cachedQueryRepository =
      new LazyWiring<>(CatalogWiring.class);
  private static final LazyWiring<CommerceCatalogValidator> cachedValidator =
      new LazyWiring<>(CatalogWiring.class);

  private static DynamoDbClient dynamoDbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static CatalogPolicies policies() {
    return cachedPolicies.get(() -> new CatalogPolicies());
  }

  private static CommerceCatalogQueryServiceV1 queryService() {
    return cachedQueryService.get(() -> new CommerceCatalogQueryServiceImplV1(queryRepository()));
  }

  private static CommerceCatalogQueryRepositoryV1 queryRepository() {
    return cachedQueryRepository.get(
        () -> new CommerceCatalogQueryRepositoryImplV1(ENV_TABLE, dynamoDbClient(), validator()));
  }

  private static CommerceCatalogValidator validator() {
    return cachedValidator.get(() -> new CommerceCatalogValidator());
  }

  public static MarkCommerceCatalogPolicyViolationApplicationServiceV1 moderationApplicationService() {
    return ModerationHolder.INSTANCE;
  }

  private static final class ModerationHolder {
    private static final MarkCommerceCatalogPolicyViolationApplicationServiceV1 INSTANCE =
        new MarkCommerceCatalogPolicyViolationApplicationServiceImplV1(
            new CommerceCatalogModerationServiceImplV1(
                new CommerceCatalogModerationDdbAdapterV1(dynamoDbClient(), ENV_TABLE)),
            queryService(), Clock.systemUTC());
  }

  public static CommerceCatalogApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () ->
            new CommerceCatalogApplicationServiceImplV1(
                policies(),
                CommerceMetricExportWiring.commandOutboundPort(dynamoDbClient()),
                queryService(),
                new GetFeaturedCommerceCatalogPage(
                    queryService(), PromotionQueryExportWiring.placementPort(), Clock.systemUTC())));
  }
}
