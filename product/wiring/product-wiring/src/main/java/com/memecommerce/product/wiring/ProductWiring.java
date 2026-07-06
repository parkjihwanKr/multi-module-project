package com.memecommerce.product.wiring;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.outbox.wiring.CommerceCatalogOutboxWiring;
import com.memecommerce.commerce.metric.wiring.export.CommerceMetricExportWiring;
import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.file.port.export.service.FileOutboundPortV1;
import com.memecommerce.file.wiring.export.FileExportWiring;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.inventory.wiring.InventoryWiring;
import com.memecommerce.notification.port.export.service.NotificationOutboundPortV1;
import com.memecommerce.notification.wiring.export.NotificationExportWiring;
import com.memecommerce.product.app.ApproveRejectProductApplicationServiceImplV1;
import com.memecommerce.product.app.CheckProductApplicationServiceImplV1;
import com.memecommerce.product.app.CreateProductApplicationServiceImplV1;
import com.memecommerce.product.app.DeleteProductApplicationServiceImplV1;
import com.memecommerce.product.app.GetProductApplicationServiceImplV1;
import com.memecommerce.product.app.PatchProductApplicationServiceImplV1;
import com.memecommerce.product.app.ProductApplicationServiceImplV1;
import com.memecommerce.product.app.access.ProductDeletedAccessPolicy;
import com.memecommerce.product.app.cleanup.ProductFileCleanupCoordinator;
import com.memecommerce.product.app.composer.ProductCatalogOutboxComposer;
import com.memecommerce.product.app.id.ProductIdGenerator;
import com.memecommerce.product.app.notification.ProductStatusNotificationSender;
import com.memecommerce.product.app.policy.ProductContentPolicy;
import com.memecommerce.product.app.policy.ProductContentPolicyImplV1;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.app.policy.ProductPoliciesImplV1;
import com.memecommerce.product.app.policy.approve.ApproveRejectProductPolicy;
import com.memecommerce.product.app.policy.approve.ApproveRejectProductPolicyImplV1;
import com.memecommerce.product.app.policy.create.CreateProductPolicy;
import com.memecommerce.product.app.policy.create.CreateProductPolicyImplV1;
import com.memecommerce.product.app.policy.get.GetProductPolicy;
import com.memecommerce.product.app.policy.get.GetProductPolicyImplV1;
import com.memecommerce.product.app.policy.patch.UpdateProductPolicy;
import com.memecommerce.product.app.policy.patch.UpdateProductPolicyImplV1;
import com.memecommerce.product.app.policy.softdelete.DeleteProductPolicy;
import com.memecommerce.product.app.policy.softdelete.DeleteProductPolicyImplV1;
import com.memecommerce.product.contract.app.ApproveRejectProductApplicationServiceV1;
import com.memecommerce.product.contract.app.CheckProductApplicationServiceV1;
import com.memecommerce.product.contract.app.CreateProductApplicationServiceV1;
import com.memecommerce.product.contract.app.DeleteProductApplicationServiceV1;
import com.memecommerce.product.contract.app.GetProductApplicationServiceV1;
import com.memecommerce.product.contract.app.PatchProductApplicationServiceV1;
import com.memecommerce.product.contract.app.ProductApplicationServiceV1;
import com.memecommerce.product.domain.factory.ProductFactoryV2;
import com.memecommerce.product.infra.repository.ProductAtomicRepositoryImplV1;
import com.memecommerce.product.infra.repository.ProductQueryRepositoryImplV1;
import com.memecommerce.product.infra.repository.ProductTxnRepositoryImplV1;
import com.memecommerce.product.infra.service.ProductCommandServiceImplV1;
import com.memecommerce.product.infra.service.ProductQueryServiceImplV1;
import com.memecommerce.product.infra.validator.ProductValidator;
import com.memecommerce.product.port.repository.ProductAtomicRepositoryV1;
import com.memecommerce.product.port.repository.ProductQueryRepositoryV1;
import com.memecommerce.product.port.repository.ProductTxnRepositoryV1;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.wiring.export.UserExportWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class ProductWiring {

  private ProductWiring() {
  }

  private static final String PRODUCT_TABLE = Optional.ofNullable(System.getenv("PRODUCTS_TABLE"))
      .orElse("memeowhub-products");
  private static final String INVENTORY_TABLE = Optional.ofNullable(System.getenv("INVENTORY_TABLE"))
      .orElse("memeowhub-inventory");
  private static final String COMMERCE_CATALOG_OUTBOX_TABLE
      = Optional.ofNullable(System.getenv("COMMERCE_CATALOG_OUTBOX_TABLE "))
      .orElse("memeowhub-catalog-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile ProductTxnRepositoryV1 cachedTxnRepository;
  private static volatile ProductQueryRepositoryV1 cachedQueryRepository;
  private static volatile ProductAtomicRepositoryV1 cachedAtomicRepository;
  private static volatile ProductFactoryV2 cachedFactoryV2;
  private static volatile ProductValidator cachedValidator;
  private static volatile ProfanityFilter cachedProfanityFilter;

  private static volatile ProductContentPolicy cachedProductContentPolicy;
  private static volatile CreateProductPolicy cachedCreateProductPolicy;
  private static volatile UpdateProductPolicy cachedUpdateProductPolicy;
  private static volatile DeleteProductPolicy cachedDeleteProductPolicy;
  private static volatile GetProductPolicy cachedGetProductPolicy;
  private static volatile ApproveRejectProductPolicy cachedApproveProductPolicy;
  private static volatile ProductPolicies cachedProductPolicies;

  private static volatile ProductQueryServiceV1 cachedQueryService;
  private static volatile ProductCommandServiceV1 cachedCommandService;

  private static volatile CreateProductApplicationServiceV1 cachedCreateApplicationService;
  private static volatile GetProductApplicationServiceV1 cachedGetApplicationService;
  private static volatile DeleteProductApplicationServiceV1 cachedDeleteApplicationService;
  private static volatile ApproveRejectProductApplicationServiceV1 cachedApproveRejectApplicationService;
  private static volatile CheckProductApplicationServiceV1 cachedCheckApplicationService;
  private static volatile PatchProductApplicationServiceV1 cachedPatchApplicationService;
  private static volatile ProductApplicationServiceV1 cachedApplicationService;
  private static volatile ProductFileCleanupCoordinator cachedFileCleanupCoordinator;
  private static volatile ProductCatalogOutboxComposer cachedCatalogOutboxComposer;
  private static volatile ProductIdGenerator cachedProductIdGenerator;
  private static volatile ProductDeletedAccessPolicy cachedDeletedAccessPolicy;
  private static volatile ProductStatusNotificationSender cachedNotificationSender;
  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (ProductWiring.class) {
      if (cachedDdbHttpClient == null) {
        cachedDdbHttpClient =
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(250))
                .socketTimeout(Duration.ofMillis(800))
                .build();
      }
      return cachedDdbHttpClient;
    }
  }

  private static ClientOverrideConfiguration ddbOverrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
        .build();
  }
  private static ProductFactoryV2 factoryV2() {
    ProductFactoryV2 local = cachedFactoryV2;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedFactoryV2 != null) return cachedFactoryV2;
      cachedFactoryV2 = new ProductFactoryV2();
      return cachedFactoryV2;
    }
  }

  public static ProductValidator validator() {
    ProductValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedValidator != null) return cachedValidator;
      cachedValidator = new ProductValidator();
      return cachedValidator;
    }
  }

  private static ProductTxnRepositoryV1 productTxnRepository(DynamoDbClient dynamoDbClient) {
    ProductTxnRepositoryV1 local = cachedTxnRepository;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedTxnRepository != null) return cachedTxnRepository;
      cachedTxnRepository = new ProductTxnRepositoryImplV1(
          dynamoDbClient, PRODUCT_TABLE, INVENTORY_TABLE,
          COMMERCE_CATALOG_OUTBOX_TABLE, validator());
      return cachedTxnRepository;
    }
  }

  public static ProductQueryRepositoryV1 productQueryRepository(DynamoDbClient dynamoDbClient) {
    ProductQueryRepositoryV1 local = cachedQueryRepository;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedQueryRepository != null) return cachedQueryRepository;
      cachedQueryRepository = new ProductQueryRepositoryImplV1(PRODUCT_TABLE, dynamoDbClient, validator());
      return cachedQueryRepository;
    }
  }

  public static ProductAtomicRepositoryV1 atomicRepository(DynamoDbClient dynamoDbClient) {
    ProductAtomicRepositoryV1 local = cachedAtomicRepository;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedAtomicRepository != null) return cachedAtomicRepository;
      cachedAtomicRepository = new ProductAtomicRepositoryImplV1(PRODUCT_TABLE, dynamoDbClient, validator());
      return cachedAtomicRepository;
    }
  }

  public static ProductQueryServiceV1 queryService(DynamoDbClient dynamoDbClient) {
    ProductQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedQueryService != null) return cachedQueryService;
      cachedQueryService = new ProductQueryServiceImplV1(productQueryRepository(dynamoDbClient));
      return cachedQueryService;
    }
  }

  public static ProductQueryServiceV1 queryService() {
    return queryService(ddbClient());
  }

  public static ProductCommandServiceV1 commandService(DynamoDbClient dynamoDbClient) {
    ProductCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedCommandService != null) return cachedCommandService;
      cachedCommandService =
          new ProductCommandServiceImplV1(
              clock(),
              factoryV2(),
              atomicRepository(dynamoDbClient),
              productTxnRepository(dynamoDbClient));
      return cachedCommandService;
    }
  }

  public static ProductCommandServiceV1 commandService() {
    return commandService(ddbClient());
  }

  private static ProfanityFilter profanityFilter() {
    ProfanityFilter local = cachedProfanityFilter;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedProfanityFilter != null) return cachedProfanityFilter;
      cachedProfanityFilter = ProfanityFilter.defaultFilter();
      return cachedProfanityFilter;
    }
  }

  private static ProductContentPolicy productContentPolicy() {
    ProductContentPolicy local = cachedProductContentPolicy;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedProductContentPolicy != null) return cachedProductContentPolicy;
      cachedProductContentPolicy = new ProductContentPolicyImplV1(profanityFilter());
      return cachedProductContentPolicy;
    }
  }

  private static CreateProductPolicy createProductPolicy() {
    CreateProductPolicy local = cachedCreateProductPolicy;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedCreateProductPolicy != null) return cachedCreateProductPolicy;
      cachedCreateProductPolicy = new CreateProductPolicyImplV1(productContentPolicy());
      return cachedCreateProductPolicy;
    }
  }

  private static UpdateProductPolicy updateProductPolicy() {
    UpdateProductPolicy local = cachedUpdateProductPolicy;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedUpdateProductPolicy != null) return cachedUpdateProductPolicy;
      cachedUpdateProductPolicy = new UpdateProductPolicyImplV1(productContentPolicy());
      return cachedUpdateProductPolicy;
    }
  }

  private static DeleteProductPolicy deleteProductPolicy() {
    DeleteProductPolicy local = cachedDeleteProductPolicy;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedDeleteProductPolicy != null) return cachedDeleteProductPolicy;
      cachedDeleteProductPolicy = new DeleteProductPolicyImplV1();
      return cachedDeleteProductPolicy;
    }
  }

  private static GetProductPolicy queryProductPolicy() {
    GetProductPolicy local = cachedGetProductPolicy;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedGetProductPolicy != null) return cachedGetProductPolicy;
      cachedGetProductPolicy = new GetProductPolicyImplV1(productContentPolicy());
      return cachedGetProductPolicy;
    }
  }

  private static ApproveRejectProductPolicy approveProductPolicy() {
    ApproveRejectProductPolicy local = cachedApproveProductPolicy;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedApproveProductPolicy != null) return cachedApproveProductPolicy;
      cachedApproveProductPolicy = new ApproveRejectProductPolicyImplV1();
      return cachedApproveProductPolicy;
    }
  }

  private static ProductPolicies productPolicies() {
    ProductPolicies local = cachedProductPolicies;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedProductPolicies != null) return cachedProductPolicies;
      cachedProductPolicies =
          new ProductPoliciesImplV1(
              createProductPolicy(),
              updateProductPolicy(),
              deleteProductPolicy(),
              queryProductPolicy(),
              approveProductPolicy());
      return cachedProductPolicies;
    }
  }

  public static ProductApplicationServiceV1 productApplicationService(
  ){
    ProductApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedApplicationService != null) return cachedApplicationService;
      DynamoDbClient dynamoDbClient = ddbClient();
      cachedApplicationService =
          new ProductApplicationServiceImplV1(
              approveRejectProductApplicationService(
                  UserExportWiring.useOutboundPort(dynamoDbClient),
                  NotificationExportWiring.outboundPort(dynamoDbClient),
                  CommerceCatalogOutboxWiring.outboundPort()),
              checkProductApplicationService(),
              createProductApplicationService(
                  UserExportWiring.useOutboundPort(dynamoDbClient),
                  FileExportWiring.outboundPort(dynamoDbClient),
                  CommerceCatalogOutboxWiring.outboundPort()),
              deleteProductApplicationService(
                  UserExportWiring.useOutboundPort(dynamoDbClient),
                  NotificationExportWiring.outboundPort(dynamoDbClient),
                  CommerceCatalogOutboxWiring.outboundPort()),
              getProductApplicationService(
                  UserExportWiring.useOutboundPort(dynamoDbClient)),
              patchProductApplicationService(
                  UserExportWiring.useOutboundPort(dynamoDbClient),
                  FileExportWiring.outboundPort(dynamoDbClient),
                  InventoryWiring.queryOutboundPort(),
                  CommerceCatalogOutboxWiring.outboundPort()));
      return cachedApplicationService;
    }
  }

  public static CreateProductApplicationServiceV1 createProductApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      FileOutboundPortV1 fileOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboundPort) {
    CreateProductApplicationServiceV1 local = cachedCreateApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedCreateApplicationService != null) return cachedCreateApplicationService;
      DynamoDbClient dynamoDbClient = ddbClient();
      cachedCreateApplicationService =
          new CreateProductApplicationServiceImplV1(
              clock(),
              commandService(dynamoDbClient),
              productPolicies(),
              userQueryOutboundPort,
              productFileCleanupCoordinator(fileOutboundPort),
              catalogOutboxComposer(commerceCatalogOutboundPort),
              idGenerator());
      return cachedCreateApplicationService;
    }
  }

  public static GetProductApplicationServiceV1 getProductApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort) {
    GetProductApplicationServiceV1 local = cachedGetApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedGetApplicationService != null) return cachedGetApplicationService;
      cachedGetApplicationService =
          new GetProductApplicationServiceImplV1(
              queryService(),
              productPolicies(),
              deletedAccessPolicy(userQueryOutboundPort),
              CommerceMetricExportWiring.commandOutboundPort(),
              CommerceMetricExportWiring.queryOutboundPort()
              );
      return cachedGetApplicationService;
    }
  }

  public static DeleteProductApplicationServiceV1 deleteProductApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      NotificationOutboundPortV1 notificationOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort) {
    DeleteProductApplicationServiceV1 local = cachedDeleteApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedDeleteApplicationService != null) return cachedDeleteApplicationService;
      cachedDeleteApplicationService =
          new DeleteProductApplicationServiceImplV1(
              queryService(),
              commandService(),
              productPolicies(),
              userQueryOutboundPort,
              catalogOutboxComposer(commerceCatalogOutboxOutboundPort),
              notificationSender(notificationOutboundPort),
              clock());
      return cachedDeleteApplicationService;
    }
  }

  public static ApproveRejectProductApplicationServiceV1 approveRejectProductApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      NotificationOutboundPortV1 notificationOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort) {
    ApproveRejectProductApplicationServiceV1 local = cachedApproveRejectApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedApproveRejectApplicationService != null) return cachedApproveRejectApplicationService;
      cachedApproveRejectApplicationService =
          new ApproveRejectProductApplicationServiceImplV1(
              queryService(),
              commandService(),
              productPolicies(),
              userQueryOutboundPort,
              catalogOutboxComposer(commerceCatalogOutboxOutboundPort),
              notificationSender(notificationOutboundPort));
      return cachedApproveRejectApplicationService;
    }
  }

  public static CheckProductApplicationServiceV1 checkProductApplicationService() {
    CheckProductApplicationServiceV1 local = cachedCheckApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedCheckApplicationService != null) return cachedCheckApplicationService;
      cachedCheckApplicationService =
          new CheckProductApplicationServiceImplV1(
              queryService(),
              productPolicies());
      return cachedCheckApplicationService;
    }
  }

  public static PatchProductApplicationServiceV1 patchProductApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      FileOutboundPortV1 fileOutboundPort,
      InventoryQueryOutboundPortV1 inventoryQueryOutboundPort,
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort
  ) {
    PatchProductApplicationServiceV1 local = cachedPatchApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedPatchApplicationService != null) return cachedPatchApplicationService;
      cachedPatchApplicationService =
          new PatchProductApplicationServiceImplV1(
              queryService(), commandService(), productPolicies(),
              userQueryOutboundPort,
              inventoryQueryOutboundPort,
              productFileCleanupCoordinator(fileOutboundPort),
              catalogOutboxComposer(commerceCatalogOutboxOutboundPort));
      return cachedPatchApplicationService;
    }
  }

  public static ProductFileCleanupCoordinator productFileCleanupCoordinator(
      FileOutboundPortV1 fileOutboundPort) {
    ProductFileCleanupCoordinator local = cachedFileCleanupCoordinator;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedFileCleanupCoordinator != null) return cachedFileCleanupCoordinator;
      cachedFileCleanupCoordinator = new ProductFileCleanupCoordinator(fileOutboundPort);
      return cachedFileCleanupCoordinator;
    }
  }

  public static ProductCatalogOutboxComposer catalogOutboxComposer(
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort) {
    ProductCatalogOutboxComposer local = cachedCatalogOutboxComposer;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedCatalogOutboxComposer != null) return cachedCatalogOutboxComposer;
      cachedCatalogOutboxComposer = new ProductCatalogOutboxComposer(commerceCatalogOutboxOutboundPort);
      return cachedCatalogOutboxComposer;
    }
  }

  public static ProductIdGenerator idGenerator() {
    ProductIdGenerator local = cachedProductIdGenerator;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedProductIdGenerator != null) return cachedProductIdGenerator;
      cachedProductIdGenerator = new ProductIdGenerator();
      return cachedProductIdGenerator;
    }
  }

  public static ProductDeletedAccessPolicy deletedAccessPolicy(
      UserQueryOutboundPortV1 userQueryOutboundPort
  ) {
    ProductDeletedAccessPolicy local = cachedDeletedAccessPolicy;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedDeletedAccessPolicy != null) return cachedDeletedAccessPolicy;
      cachedDeletedAccessPolicy = new ProductDeletedAccessPolicy(userQueryOutboundPort);
      return cachedDeletedAccessPolicy;
    }
  }

  public static ProductStatusNotificationSender notificationSender(
      NotificationOutboundPortV1 notificationOutboundPort
  ) {
    ProductStatusNotificationSender local = cachedNotificationSender;
    if (local != null)
      return local;

    synchronized (ProductWiring.class) {
      if (cachedNotificationSender != null)
        return cachedNotificationSender;
      cachedNotificationSender = new ProductStatusNotificationSender(notificationOutboundPort);
      return cachedNotificationSender;
    }
  }
}
