package com.memecommerce.product.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.aws.ddb.AwsClients;
import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.platform.core.time.PlatformClocks;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.product.app.ProductApplicationServiceImplV1;
import com.memecommerce.product.app.ProductEventApplicationServiceImplV1;
import com.memecommerce.product.app.policy.ApproveRejectProductPolicy;
import com.memecommerce.product.app.policy.ApproveRejectProductPolicyImplV1;
import com.memecommerce.product.app.policy.CreateProductPolicy;
import com.memecommerce.product.app.policy.CreateProductPolicyImplV1;
import com.memecommerce.product.app.policy.DeleteProductPolicy;
import com.memecommerce.product.app.policy.DeleteProductPolicyImplV1;
import com.memecommerce.product.app.policy.ProductContentPolicy;
import com.memecommerce.product.app.policy.ProductContentPolicyImplV1;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.app.policy.ProductPoliciesImplV1;
import com.memecommerce.product.app.policy.QueryProductPolicy;
import com.memecommerce.product.app.policy.QueryProductPolicyImplV1;
import com.memecommerce.product.app.policy.UpdateProductPolicy;
import com.memecommerce.product.app.policy.UpdateProductPolicyImplV1;
import com.memecommerce.product.domain.factory.ProductFactory;
import com.memecommerce.product.domain.factory.ProductFactoryV2;
import com.memecommerce.product.infra.export.ProductCommandOutboundPortImplV1;
import com.memecommerce.product.infra.export.ProductQueryOutboundPortImplV1;
import com.memecommerce.product.infra.repository.ProductAtomicRepositoryImplV1;
import com.memecommerce.product.infra.repository.ProductQueryRepositoryImplV1;
import com.memecommerce.product.infra.repository.ProductRepositoryImplV1;
import com.memecommerce.product.infra.repository.ProductTxnRepositoryImplV1;
import com.memecommerce.product.infra.service.ProductCommandServiceImplV1;
import com.memecommerce.product.infra.service.ProductDraftEventProcessorServiceImplV1;
import com.memecommerce.product.infra.service.ProductQueryServiceImplV1;
import com.memecommerce.product.infra.service.ProductServiceImplV1;
import com.memecommerce.product.infra.validator.ProductValidator;
import com.memecommerce.product.port.app.ProductApplicationServiceV1;
import com.memecommerce.product.port.app.ProductHotDealApplicationServiceV1;
import com.memecommerce.product.port.export.ProductCommandOutboundPortV1;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.repository.ProductAtomicRepositoryV1;
import com.memecommerce.product.port.repository.ProductQueryRepositoryV1;
import com.memecommerce.product.port.repository.ProductRepositoryV1;
import com.memecommerce.product.port.repository.ProductTxnRepositoryV1;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.service.ProductDraftEventProcessorServiceV1;
import com.memecommerce.product.port.service.ProductEventApplicationServiceV1;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class ProductWiring {
  private ProductWiring() {}

  private static final String PRODUCT_TABLE = Optional.ofNullable(System.getenv("PRODUCTS_TABLE"))
      .orElse("memecommerce-products");

  private static final String INVENTORY_TABLE = Optional.ofNullable(System.getenv("INVENTORY_TABLE"))
      .orElse("memecommerce-inventory");

  private static final String PRODUCT_DRAFT_EVENT_QUEUE_URL =
      Optional.ofNullable(System.getenv("PRODUCT_DRAFT_EVENT_QUEUE_URL"))
          .orElse("product.draft-created.fifo");

  private static DynamoDbClient ddb() { return AwsClients.DDB; }
  private static DynamoDbEnhancedClient enhancedDdb(){
    return AwsClients.ENH;
  }
  private static Clock clock() { return PlatformClocks.utc(); }

  private static volatile ProductRepositoryV1 cachedRepository;
  private static volatile ProductTxnRepositoryV1 cachedTxnRepository;
  private static volatile ProductQueryRepositoryV1 cachedQueryRepository;
  private static volatile ProductAtomicRepositoryV1 cachedAtomicRepository;
  private static volatile ProductFactory cachedFactory;
  private static volatile ProductFactoryV2 cachedFactoryV2;
  private static volatile ProductValidator cachedValidator;
  private static volatile ProfanityFilter cachedProfanityFilter;
  private static volatile ProductContentPolicy cachedProductContentPolicy;
  private static volatile CreateProductPolicy cachedCreateProductPolicy;
  private static volatile UpdateProductPolicy cachedUpdateProductPolicy;
  private static volatile DeleteProductPolicy cachedDeleteProductPolicy;
  private static volatile QueryProductPolicy cachedQueryProductPolicy;
  private static volatile ApproveRejectProductPolicy cachedApproveProductPolicy;
  private static volatile ProductPolicies cachedProductPolicies;
  private static volatile ProductServiceV1 cachedService;
  private static volatile ProductQueryServiceV1 cachedQueryService;
  private static volatile ProductCommandServiceV1 cachedCommandService;
  private static volatile ProductApplicationServiceV1 cachedApplicationService;
  private static volatile ProductHotDealApplicationServiceV1 cachedHotDealApplicationService;
  private static volatile ProductDraftEventProcessorServiceV1 cachedDraftEventProcessorService;
  private static volatile ProductEventApplicationServiceV1 cachedEventApplicationService;
  private static volatile ProductQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile ProductCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile SqsEventPublisher cachedSqsEventPublisher;

  // 1) product factory
  private static ProductFactory productFactory() {
    ProductFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedFactory != null) return cachedFactory;
      cachedFactory = new ProductFactory(clock());
      return cachedFactory;
    }
  }

  private static ProductFactoryV2 factoryV2() {
    ProductFactoryV2 local = cachedFactoryV2;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedFactory != null) return cachedFactoryV2;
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

  // 1) product ?¥Î? repo
  private static ProductRepositoryV1 productRepository() {
    ProductRepositoryV1 local = cachedRepository;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedRepository != null) return cachedRepository;
      cachedRepository = new ProductRepositoryImplV1(enhancedDdb(), PRODUCT_TABLE, ddb());
      return cachedRepository;
    }
  }

  private static ProductTxnRepositoryV1 productTxnRepository() {
    ProductTxnRepositoryV1 local = cachedTxnRepository;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedTxnRepository != null) return cachedTxnRepository;
      cachedTxnRepository = new ProductTxnRepositoryImplV1(ddb(), PRODUCT_TABLE, INVENTORY_TABLE);
      return cachedTxnRepository;
    }
  }

  // 3) domain service
  public static ProductServiceV1 service() {
    ProductServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedService != null) return cachedService;

      cachedService = new ProductServiceImplV1(productFactory(), productRepository());
      return cachedService;
    }
  }

  // 3) domain service
  public static ProductQueryServiceV1 queryService() {
    ProductQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedQueryService != null) return cachedQueryService;
      cachedQueryService = new ProductQueryServiceImplV1(productQueryRepository());
      return cachedQueryService;
    }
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

  private static QueryProductPolicy queryProductPolicy() {
    QueryProductPolicy local = cachedQueryProductPolicy;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedQueryProductPolicy != null) return cachedQueryProductPolicy;
      cachedQueryProductPolicy = new QueryProductPolicyImplV1(productContentPolicy());
      return cachedQueryProductPolicy;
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

  public static ProductCommandServiceV1 commandService() {
    ProductCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedCommandService != null) return cachedCommandService;
      cachedCommandService
          = new ProductCommandServiceImplV1(clock(), factoryV2(), atomicRepository(), productTxnRepository());
      return cachedCommandService;
    }
  }

  // 4) app service
  public static ProductApplicationServiceV1 productApplicationService(
      UserQueryOutboundPortV1 userOutboundPort,
      FileOutboundPortV1 fileOutboundPort,
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort,
      InventoryQueryOutboundPortV1 inventoryQueryOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort) {
    ProductApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedApplicationService != null) return cachedApplicationService;
      cachedApplicationService = new ProductApplicationServiceImplV1(
          service(), queryService(), commandService(), productPolicies(),
          userOutboundPort,
          fileOutboundPort,
          inventoryQueryOutboundPort,
          notificationCommandOutboundPort);
      return cachedApplicationService;
    }
  }

  public static ProductEventApplicationServiceV1 productEventApplicationService(
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort) {
    ProductEventApplicationServiceV1 local = cachedEventApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedEventApplicationService != null) return cachedEventApplicationService;

      cachedEventApplicationService =
          new ProductEventApplicationServiceImplV1(
              productDraftEventProcessorService(),
              notificationCommandOutboundPort);
      return cachedEventApplicationService;
    }
  }

  // 5) outbound port
  public static ProductQueryOutboundPortV1 useQueryOutboundPort() {
    ProductQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedQueryOutboundPort != null) return cachedQueryOutboundPort;

      cachedQueryOutboundPort
          = new ProductQueryOutboundPortImplV1(productQueryRepository());
      return cachedQueryOutboundPort;
    }
  }

  // TODO : ?¥Îûò?§Îßå ?®Í≤®???ÅÌô©?¥Í∏∞?? ?πÏû•???∞Í≤∞???ÑÏöîÍ∞Ä ?ÜÏùå.
  public static ProductCommandOutboundPortV1 useCommandOutboundPort(){
    ProductCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedCommandOutboundPort != null) return cachedCommandOutboundPort;

      cachedCommandOutboundPort = new ProductCommandOutboundPortImplV1(clock(), atomicRepository());
      return cachedCommandOutboundPort;
    }
  }
  public static ProductQueryRepositoryV1 productQueryRepository(){
    ProductQueryRepositoryV1 local = cachedQueryRepository;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedQueryRepository != null) return cachedQueryRepository;

      cachedQueryRepository = new ProductQueryRepositoryImplV1(PRODUCT_TABLE, ddb(), validator());
      return cachedQueryRepository;
    }
  }

  public static ProductAtomicRepositoryV1 atomicRepository() {
    ProductAtomicRepositoryV1 local = cachedAtomicRepository;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedAtomicRepository != null) return cachedAtomicRepository;

      cachedAtomicRepository = new ProductAtomicRepositoryImplV1(PRODUCT_TABLE, ddb(), validator());
      return cachedAtomicRepository;
    }
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedObjectMapper == null) {
        cachedObjectMapper = JsonMapperFactory.defaultMapper();
      }
      return cachedObjectMapper;
    }
  }

  private static SqsEventPublisher sqsEventPublisher() {
    SqsEventPublisher local = cachedSqsEventPublisher;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedSqsEventPublisher == null) {
        cachedSqsEventPublisher = new SqsEventPublisher(objectMapper());
      }
      return cachedSqsEventPublisher;
    }
  }

  private static ProductDraftEventProcessorServiceV1 productDraftEventProcessorService() {
    ProductDraftEventProcessorServiceV1 local = cachedDraftEventProcessorService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedDraftEventProcessorService != null) return cachedDraftEventProcessorService;

      cachedDraftEventProcessorService =
          new ProductDraftEventProcessorServiceImplV1(
              sqsEventPublisher(),
              requireNonBlank("PRODUCT_DRAFT_EVENT_QUEUE_URL", PRODUCT_DRAFT_EVENT_QUEUE_URL));
      return cachedDraftEventProcessorService;
    }
  }

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }


}
