package com.memecommerce.product.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.utils.ProfanityFilter;
import com.memecommerce.file.port.export.FileOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.platform.aws.ddb.AwsClients;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.platform.core.time.PlatformClocks;
import com.memecommerce.product.app.ApproveRejectProductApplicationServiceImplV1;
import com.memecommerce.product.app.CheckProductApplicationServiceImplV1;
import com.memecommerce.product.app.CreateProductApplicationServiceImplV1;
import com.memecommerce.product.app.DeleteProductApplicationServiceImplV1;
import com.memecommerce.product.app.GetProductApplicationServiceImplV1;
import com.memecommerce.product.app.PatchProductApplicationServiceImplV1;
import com.memecommerce.product.app.ProductApplicationServiceImplV1;
import com.memecommerce.product.app.ProductEventApplicationServiceImplV1;
import com.memecommerce.product.app.SearchProductApplicationServiceImplV1;
import com.memecommerce.product.app.policy.ProductContentPolicy;
import com.memecommerce.product.app.policy.ProductContentPolicyImplV1;
import com.memecommerce.product.app.policy.ProductPolicies;
import com.memecommerce.product.app.policy.ProductPoliciesImplV1;
import com.memecommerce.product.app.policy.QueryProductPolicy;
import com.memecommerce.product.app.policy.QueryProductPolicyImplV1;
import com.memecommerce.product.app.policy.approve.ApproveRejectProductPolicy;
import com.memecommerce.product.app.policy.approve.ApproveRejectProductPolicyImplV1;
import com.memecommerce.product.app.policy.create.CreateProductPolicy;
import com.memecommerce.product.app.policy.create.CreateProductPolicyImplV1;
import com.memecommerce.product.app.policy.patch.UpdateProductPolicy;
import com.memecommerce.product.app.policy.patch.UpdateProductPolicyImplV1;
import com.memecommerce.product.app.policy.softdelete.DeleteProductPolicy;
import com.memecommerce.product.app.policy.softdelete.DeleteProductPolicyImplV1;
import com.memecommerce.product.domain.factory.ProductFactory;
import com.memecommerce.product.domain.factory.ProductFactoryV2;
import com.memecommerce.product.infra.export.AlgoliaProductSearchOutboundPortImplV1;
import com.memecommerce.product.infra.export.OpenSearchProductSearchOutboundPortImplV1;
import com.memecommerce.product.infra.export.ProductCommandOutboundPortImplV1;
import com.memecommerce.product.infra.export.ProductQueryOutboundPortImplV1;
import com.memecommerce.product.infra.repository.AlgoliaProductSearchRepositoryImplV1;
import com.memecommerce.product.infra.repository.OpenSearchProductSearchRepositoryImplV1;
import com.memecommerce.product.infra.repository.ProductAtomicRepositoryImplV1;
import com.memecommerce.product.infra.repository.ProductQueryRepositoryImplV1;
import com.memecommerce.product.infra.repository.ProductRepositoryImplV1;
import com.memecommerce.product.infra.repository.ProductTxnRepositoryImplV1;
import com.memecommerce.product.infra.service.ProductCommandServiceImplV1;
import com.memecommerce.product.infra.service.ProductDraftEventProcessorServiceImplV1;
import com.memecommerce.product.infra.service.ProductQueryServiceImplV1;
import com.memecommerce.product.infra.service.ProductServiceImplV1;
import com.memecommerce.product.infra.validator.ProductValidator;
import com.memecommerce.product.port.app.ApproveRejectProductApplicationServiceV1;
import com.memecommerce.product.port.app.CheckProductApplicationServiceV1;
import com.memecommerce.product.port.app.CreateProductApplicationServiceV1;
import com.memecommerce.product.port.app.DeleteProductApplicationServiceV1;
import com.memecommerce.product.port.app.GetProductApplicationServiceV1;
import com.memecommerce.product.port.app.PatchProductApplicationServiceV1;
import com.memecommerce.product.port.app.ProductApplicationServiceV1;
import com.memecommerce.product.port.app.SearchProductApplicationServiceV1;
import com.memecommerce.product.port.export.ProductCommandOutboundPortV1;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.export.ProductSearchOutboundPortV1;
import com.memecommerce.product.port.repository.ProductAtomicRepositoryV1;
import com.memecommerce.product.port.repository.ProductQueryRepositoryV1;
import com.memecommerce.product.port.repository.ProductRepositoryV1;
import com.memecommerce.product.port.repository.ProductSearchRepositoryV1;
import com.memecommerce.product.port.repository.ProductTxnRepositoryV1;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.service.ProductDraftEventProcessorServiceV1;
import com.memecommerce.product.port.service.ProductEventApplicationServiceV1;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.product.port.usecase.provider.ProductSearchProvider;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.transport.aws.AwsSdk2Transport;
import org.opensearch.client.transport.aws.AwsSdk2TransportOptions;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class ProductWiring {

  private ProductWiring() {
  }

  private static final String PRODUCT_TABLE = Optional.ofNullable(System.getenv("PRODUCTS_TABLE"))
      .orElse("memecommerce-products");

  private static final String INVENTORY_TABLE = Optional.ofNullable(System.getenv("INVENTORY_TABLE"))
      .orElse("memecommerce-inventory");

  private static final String PRODUCT_DRAFT_EVENT_QUEUE_URL =
      Optional.ofNullable(System.getenv("PRODUCT_DRAFT_EVENT_QUEUE_URL"))
          .orElse("product.draft-created.fifo");

  private static final String PRODUCT_SEARCH_PROVIDER =
      Optional.ofNullable(System.getenv("PRODUCT_SEARCH_PROVIDER"))
          .orElse("");

  private static final String DEPLOY_ENV =
      Optional.ofNullable(System.getenv("DEPLOY_ENV"))
          .orElse("dev");

  private static final String PRODUCT_SEARCH_INDEX_NAME =
      Optional.ofNullable(System.getenv("PRODUCT_SEARCH_INDEX_NAME"))
          .orElse("products");

  private static final String OPENSEARCH_ENDPOINT =
      Optional.ofNullable(System.getenv("OPENSEARCH_ENDPOINT"))
          .orElse("");

  private static final String ALGOLIA_APPLICATION_ID =
      Optional.ofNullable(System.getenv("ALGOLIA_APPLICATION_ID"))
          .orElse("");

  private static final String ALGOLIA_SEARCH_API_KEY =
      Optional.ofNullable(System.getenv("ALGOLIA_SEARCH_API_KEY"))
          .orElse("");

  private static final String AWS_REGION =
      Optional.ofNullable(System.getenv("AWS_REGION"))
          .orElse("ap-northeast-2");

  private static DynamoDbClient ddb() {
    return AwsClients.DDB;
  }

  private static DynamoDbEnhancedClient enhancedDdb() {
    return AwsClients.ENH;
  }

  private static Clock clock() {
    return PlatformClocks.utc();
  }

  private static volatile ProductRepositoryV1 cachedRepository;
  private static volatile ProductTxnRepositoryV1 cachedTxnRepository;
  private static volatile ProductQueryRepositoryV1 cachedQueryRepository;
  private static volatile ProductAtomicRepositoryV1 cachedAtomicRepository;

  private static volatile ProductSearchRepositoryV1 cachedSearchRepository;
  private static volatile ProductSearchOutboundPortV1 cachedSearchOutboundPort;
  private static volatile HttpClient cachedHttpClient;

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

  private static volatile CreateProductApplicationServiceV1 cachedCreateApplicationService;
  private static volatile GetProductApplicationServiceV1 cachedGetApplicationService;
  private static volatile DeleteProductApplicationServiceV1 cachedDeleteApplicationService;
  private static volatile ApproveRejectProductApplicationServiceV1 cachedApproveRejectApplicationService;
  private static volatile CheckProductApplicationServiceV1 cachedCheckApplicationService;
  private static volatile SearchProductApplicationServiceV1 cachedSearchApplicationService;
  private static volatile PatchProductApplicationServiceV1 cachedPatchApplicationService;
  private static volatile ProductApplicationServiceV1 cachedApplicationService;
  private static volatile ProductDraftEventProcessorServiceV1 cachedDraftEventProcessorService;
  private static volatile ProductEventApplicationServiceV1 cachedEventApplicationService;

  private static volatile ProductQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile ProductCommandOutboundPortV1 cachedCommandOutboundPort;

  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile SqsEventPublisher cachedSqsEventPublisher;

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
      cachedTxnRepository = new ProductTxnRepositoryImplV1(
          ddb(), PRODUCT_TABLE, INVENTORY_TABLE, validator());
      return cachedTxnRepository;
    }
  }

  public static ProductQueryRepositoryV1 productQueryRepository() {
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

  public static ProductServiceV1 service() {
    ProductServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedService != null) return cachedService;
      cachedService = new ProductServiceImplV1(productFactory(), productRepository());
      return cachedService;
    }
  }

  public static ProductQueryServiceV1 queryService() {
    ProductQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedQueryService != null) return cachedQueryService;
      cachedQueryService = new ProductQueryServiceImplV1(productQueryRepository());
      return cachedQueryService;
    }
  }

  public static ProductCommandServiceV1 commandService() {
    ProductCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedCommandService != null) return cachedCommandService;
      cachedCommandService =
          new ProductCommandServiceImplV1(clock(), factoryV2(), atomicRepository(), productTxnRepository());
      return cachedCommandService;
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

  public static ProductApplicationServiceV1 productApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      FileOutboundPortV1 fileOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort,
      InventoryQueryOutboundPortV1 inventoryQueryOutboundPort
  ){
    ProductApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedApplicationService != null) return cachedApplicationService;
      cachedApplicationService =
          new ProductApplicationServiceImplV1(
              approveRejectProductApplicationService(
                  userQueryOutboundPort, notificationCommandOutboundPort),
              checkProductApplicationService(),
              createProductApplicationService(
                  userQueryOutboundPort, fileOutboundPort),
              deleteProductApplicationService(
                  userQueryOutboundPort, notificationCommandOutboundPort),
              getProductApplicationService(
                  userQueryOutboundPort),
              patchProductApplicationService(
                  userQueryOutboundPort, fileOutboundPort, inventoryQueryOutboundPort),
              request -> searchProductApplicationService().search(request));
      return cachedApplicationService;
    }
  }

  public static CreateProductApplicationServiceV1 createProductApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      FileOutboundPortV1 fileOutboundPort) {
    CreateProductApplicationServiceV1 local = cachedCreateApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedCreateApplicationService != null) return cachedCreateApplicationService;
      cachedCreateApplicationService =
          new CreateProductApplicationServiceImplV1(
              commandService(),
              productPolicies(),
              userQueryOutboundPort,
              fileOutboundPort);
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
              service(),
              productPolicies(),
              userQueryOutboundPort);
      return cachedGetApplicationService;
    }
  }

  public static DeleteProductApplicationServiceV1 deleteProductApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort) {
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
              notificationCommandOutboundPort,
              clock());
      return cachedDeleteApplicationService;
    }
  }

  public static ApproveRejectProductApplicationServiceV1 approveRejectProductApplicationService(
      UserQueryOutboundPortV1 userQueryOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort) {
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
              notificationCommandOutboundPort);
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
      InventoryQueryOutboundPortV1 inventoryQueryOutboundPort
  ) {
    PatchProductApplicationServiceV1 local = cachedPatchApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedPatchApplicationService != null) return cachedPatchApplicationService;
      cachedPatchApplicationService =
          new PatchProductApplicationServiceImplV1(
              service(), commandService(), productPolicies(),
              userQueryOutboundPort, fileOutboundPort, inventoryQueryOutboundPort);
      return cachedPatchApplicationService;
    }
  }

  public static SearchProductApplicationServiceV1 searchProductApplicationService() {
    SearchProductApplicationServiceV1 local = cachedSearchApplicationService;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedSearchApplicationService != null) return cachedSearchApplicationService;
      cachedSearchApplicationService =
          new SearchProductApplicationServiceImplV1(productSearchOutboundPort());
      return cachedSearchApplicationService;
    }
  }

  public static ProductQueryOutboundPortV1 useQueryOutboundPort() {
    ProductQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedQueryOutboundPort != null) return cachedQueryOutboundPort;
      cachedQueryOutboundPort = new ProductQueryOutboundPortImplV1(productQueryRepository());
      return cachedQueryOutboundPort;
    }
  }

  public static ProductCommandOutboundPortV1 useCommandOutboundPort() {
    ProductCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedCommandOutboundPort != null) return cachedCommandOutboundPort;
      cachedCommandOutboundPort = new ProductCommandOutboundPortImplV1(clock(), atomicRepository());
      return cachedCommandOutboundPort;
    }
  }

  public static ProductSearchOutboundPortV1 productSearchOutboundPort() {
    ProductSearchOutboundPortV1 local = cachedSearchOutboundPort;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedSearchOutboundPort != null) return cachedSearchOutboundPort;
      ProductSearchRepositoryV1 repository = productSearchRepository();
      cachedSearchOutboundPort =
          resolveSearchProvider() == ProductSearchProvider.ALGOLIA
              ? new AlgoliaProductSearchOutboundPortImplV1(repository)
              : new OpenSearchProductSearchOutboundPortImplV1(repository);
      return cachedSearchOutboundPort;
    }
  }

  private static ProductSearchRepositoryV1 productSearchRepository() {
    ProductSearchRepositoryV1 local = cachedSearchRepository;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedSearchRepository != null) return cachedSearchRepository;
      ProductSearchProvider provider = resolveSearchProvider();
      if (provider != null) {
        cachedSearchRepository =
            provider == ProductSearchProvider.ALGOLIA
                ? algoliaSearchRepository()
                : openSearchRepository();
        return cachedSearchRepository;
      }
      throw new IllegalStateException(
          "ProductSearchRepository wiring is not configured. "
              + "OpenSearchClient 또는 Algolia client 주입 구성을 먼저 추가해야 합니다.");
    }
  }

  private static ProductSearchProvider resolveSearchProvider() {
    String provider = PRODUCT_SEARCH_PROVIDER;
    if (provider == null || provider.isBlank()) {
      provider = isProd() ? "opensearch" : "algolia";
    }
    return ProductSearchProvider.from(provider);
  }

  private static boolean isProd() {
    return "prod".equalsIgnoreCase(DEPLOY_ENV)
        || "production".equalsIgnoreCase(DEPLOY_ENV);
  }

  private static ProductSearchRepositoryV1 algoliaSearchRepository() {
    return new AlgoliaProductSearchRepositoryImplV1(
        httpClient(),
        objectMapper(),
        requireNonBlank("ALGOLIA_APPLICATION_ID", ALGOLIA_APPLICATION_ID),
        requireNonBlank("ALGOLIA_SEARCH_API_KEY", ALGOLIA_SEARCH_API_KEY),
        requireNonBlank("PRODUCT_SEARCH_INDEX_NAME", PRODUCT_SEARCH_INDEX_NAME));
  }

  private static ProductSearchRepositoryV1 openSearchRepository() {
    return new OpenSearchProductSearchRepositoryImplV1(
        openSearchClient(),
        requireNonBlank("PRODUCT_SEARCH_INDEX_NAME", PRODUCT_SEARCH_INDEX_NAME));
  }

  private static OpenSearchClient openSearchClient() {
    URI endpoint = URI.create(requireNonBlank("OPENSEARCH_ENDPOINT", OPENSEARCH_ENDPOINT));
    AwsSdk2TransportOptions options =
        AwsSdk2TransportOptions.builder()
            .setCredentials(DefaultCredentialsProvider.create())
            .build();
    return new OpenSearchClient(
        new AwsSdk2Transport(
            ApacheHttpClient.builder().build(),
            endpoint.getHost(),
            "aoss",
            Region.of(requireNonBlank("AWS_REGION", AWS_REGION)),
            options));
  }

  private static HttpClient httpClient() {
    HttpClient local = cachedHttpClient;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedHttpClient != null) return cachedHttpClient;
      cachedHttpClient = HttpClient.newBuilder()
          .connectTimeout(Duration.ofSeconds(3))
          .build();
      return cachedHttpClient;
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

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedObjectMapper != null) return cachedObjectMapper;
      cachedObjectMapper = JsonMapperFactory.defaultMapper();
      return cachedObjectMapper;
    }
  }

  private static SqsEventPublisher sqsEventPublisher() {
    SqsEventPublisher local = cachedSqsEventPublisher;
    if (local != null) return local;

    synchronized (ProductWiring.class) {
      if (cachedSqsEventPublisher != null) return cachedSqsEventPublisher;
      cachedSqsEventPublisher = new SqsEventPublisher(objectMapper());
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
