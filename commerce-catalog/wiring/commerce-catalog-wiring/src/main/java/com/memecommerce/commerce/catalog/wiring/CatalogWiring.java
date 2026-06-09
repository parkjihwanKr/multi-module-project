package com.memecommerce.commerce.catalog.wiring;

import com.memecommerce.commerce.catalog.app.CommerceCatalogApplicationServiceImplV1;
import com.memecommerce.commerce.catalog.app.policy.CatalogPolicies;
import com.memecommerce.commerce.catalog.infra.repository.CommerceCatalogQueryRepositoryImplV1;
import com.memecommerce.commerce.catalog.infra.service.CommerceCatalogQueryServiceImplV1;
import com.memecommerce.commerce.catalog.infra.validator.CommerceCatalogValidator;
import com.memecommerce.commerce.catalog.port.app.CommerceCatalogApplicationServiceV1;
import com.memecommerce.commerce.catalog.port.repository.CommerceCatalogQueryRepositoryV1;
import com.memecommerce.commerce.catalog.port.service.CommerceCatalogQueryServiceV1;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.platform.aws.ddb.AwsClients;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CatalogWiring {
  private CatalogWiring(){}

  private static volatile CatalogPolicies cachedPolicies;
  private static volatile CommerceCatalogApplicationServiceV1 cachedApplicationService;
  private static volatile CommerceCatalogQueryServiceV1 cachedQueryService;
  private static volatile CommerceCatalogQueryRepositoryV1 cachedQueryRepository;
  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("CATALOG_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ENV_TABLE")))
          .orElse("memecommerce-catalog");
  private static volatile CommerceCatalogValidator cachedValidator;
  public static DynamoDbClient dynamoDbClient() {
    return AwsClients.DDB;
  }
  public static CatalogPolicies policies() {
    CatalogPolicies local = cachedPolicies;
    if (local != null) return local;

    synchronized (CatalogWiring.class) {
      if (cachedPolicies == null) cachedPolicies = new CatalogPolicies();
      return cachedPolicies;
    }
  }

  public static CommerceCatalogQueryServiceV1 queryService() {
    CommerceCatalogQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (CatalogWiring.class) {
      if (cachedQueryService == null)
        cachedQueryService = new CommerceCatalogQueryServiceImplV1(queryRepository());
      return cachedQueryService;
    }
  }

  public static CommerceCatalogQueryRepositoryV1 queryRepository() {
    CommerceCatalogQueryRepositoryV1 local = cachedQueryRepository;
    if (local != null) return local;

    synchronized (CatalogWiring.class) {
      if (cachedQueryRepository == null)
        cachedQueryRepository = new CommerceCatalogQueryRepositoryImplV1(
            ENV_TABLE, dynamoDbClient(), validator());
      return cachedQueryRepository;
    }
  }

  public static CommerceCatalogValidator validator() {
    CommerceCatalogValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (CatalogWiring.class) {
      if (cachedValidator == null)
        cachedValidator = new CommerceCatalogValidator();
      return cachedValidator;
    }
  }

  public static CommerceCatalogApplicationServiceV1 applicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort) {
    CommerceCatalogApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (CatalogWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService =
            new CommerceCatalogApplicationServiceImplV1(
                policies(),
                queryService(),
                userQueryOutboundPort,
                productQueryOutboundPort,
                emojiQueryOutboundPort,
                memeEmojiQueryOutboundPort);
      }
      return cachedApplicationService;
    }
  }
}
