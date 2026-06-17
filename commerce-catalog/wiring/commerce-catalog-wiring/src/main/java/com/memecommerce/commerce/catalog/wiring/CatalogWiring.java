package com.memecommerce.commerce.catalog.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.app.CommerceCatalogApplicationServiceImplV1;
import com.memecommerce.commerce.catalog.app.CommerceCatalogEventApplicationServiceImplV1;
import com.memecommerce.commerce.catalog.app.policy.CatalogPolicies;
import com.memecommerce.commerce.catalog.infra.export.AlgoliaCommerceCatalogSearchOutboundPortImplV1;
import com.memecommerce.commerce.catalog.infra.export.OpenSearchCommerceCatalogSearchOutboundPortImplV1;
import com.memecommerce.commerce.catalog.infra.repository.AlgoliaCatalogSearchRepositoryImplV1;
import com.memecommerce.commerce.catalog.infra.repository.CommerceCatalogAtomicRepositoryImplV1;
import com.memecommerce.commerce.catalog.infra.repository.CommerceCatalogQueryRepositoryImplV1;
import com.memecommerce.commerce.catalog.infra.repository.OpenSearchCatalogSearchRepositoryImplV1;
import com.memecommerce.commerce.catalog.infra.service.CommerceCatalogCommandServiceImplV1;
import com.memecommerce.commerce.catalog.infra.service.CommerceCatalogQueryServiceImplV1;
import com.memecommerce.commerce.catalog.infra.validator.CommerceCatalogValidator;
import com.memecommerce.commerce.catalog.outbox.port.export.CommerceCatalogOutboxOutboundPortV1;
import com.memecommerce.commerce.catalog.port.app.CommerceCatalogApplicationServiceV1;
import com.memecommerce.commerce.catalog.port.app.CommerceCatalogEventApplicationServiceV1;
import com.memecommerce.commerce.catalog.port.export.CommerceCatalogSearchOutboundPortV1;
import com.memecommerce.commerce.catalog.port.repository.CommerceCatalogAtomicRepositoryV1;
import com.memecommerce.commerce.catalog.port.repository.CommerceCatalogQueryRepositoryV1;
import com.memecommerce.commerce.catalog.port.repository.CommerceCatalogSearchRepositoryV1;
import com.memecommerce.commerce.catalog.port.service.CommerceCatalogCommandServiceV1;
import com.memecommerce.commerce.catalog.port.service.CommerceCatalogQueryServiceV1;
import com.memecommerce.commerce.catalog.port.usecase.provider.CommerceCatalogSearchProvider;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.platform.aws.ddb.AwsClients;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.transport.aws.AwsSdk2Transport;
import org.opensearch.client.transport.aws.AwsSdk2TransportOptions;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CatalogWiring {
  private CatalogWiring(){}

  private static volatile CatalogPolicies cachedPolicies;
  private static volatile CommerceCatalogApplicationServiceV1 cachedApplicationService;
  private static volatile CommerceCatalogEventApplicationServiceV1 cachedEventApplicationService;
  private static volatile CommerceCatalogQueryServiceV1 cachedQueryService;
  private static volatile CommerceCatalogCommandServiceV1 cachedCommandService;
  private static volatile CommerceCatalogQueryRepositoryV1 cachedQueryRepository;
  private static volatile CommerceCatalogAtomicRepositoryV1 cachedAtomicRepository;
  private static volatile CommerceCatalogSearchRepositoryV1 cachedSearchRepository;
  private static volatile CommerceCatalogSearchOutboundPortV1 cachedSearchOutboundPort;
  private static volatile HttpClient cachedHttpClient;
  private static volatile ObjectMapper cachedObjectMapper;
  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("CATALOG_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ENV_TABLE")))
          .orElse("memecommerce-catalog");
  private static final String COMMERCE_CATALOG_SEARCH_PROVIDER =
      Optional.ofNullable(System.getenv("COMMERCE_CATALOG_SEARCH_PROVIDER"))
          .orElse("");
  private static final String COMMERCE_CATALOG_SEARCH_INDEX_NAME =
      Optional.ofNullable(System.getenv("COMMERCE_CATALOG_SEARCH_INDEX_NAME"))
          .orElse("commerce-catalog");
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
  private static final String DEPLOY_ENV =
      Optional.ofNullable(System.getenv("DEPLOY_ENV"))
          .orElse("dev");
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

  public static CommerceCatalogCommandServiceV1 commandService() {
    CommerceCatalogCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (CatalogWiring.class) {
      if (cachedCommandService == null)
        cachedCommandService = new CommerceCatalogCommandServiceImplV1(atomicRepository());
      return cachedCommandService;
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

  public static CommerceCatalogAtomicRepositoryV1 atomicRepository() {
    CommerceCatalogAtomicRepositoryV1 local = cachedAtomicRepository;
    if (local != null) return local;

    synchronized (CatalogWiring.class) {
      if (cachedAtomicRepository == null)
        cachedAtomicRepository = new CommerceCatalogAtomicRepositoryImplV1(
            ENV_TABLE, dynamoDbClient(), validator());
      return cachedAtomicRepository;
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
                searchOutboundPort());
      }
      return cachedApplicationService;
    }
  }

  public static CommerceCatalogSearchOutboundPortV1 searchOutboundPort() {
    CommerceCatalogSearchOutboundPortV1 local = cachedSearchOutboundPort;
    if (local != null) return local;

    synchronized (CatalogWiring.class) {
      if (cachedSearchOutboundPort != null) return cachedSearchOutboundPort;
      CommerceCatalogSearchRepositoryV1 repository = searchRepository();
      cachedSearchOutboundPort =
          resolveSearchProvider() == CommerceCatalogSearchProvider.ALGOLIA
              ? new AlgoliaCommerceCatalogSearchOutboundPortImplV1(repository)
              : new OpenSearchCommerceCatalogSearchOutboundPortImplV1(repository);
      return cachedSearchOutboundPort;
    }
  }

  private static CommerceCatalogSearchRepositoryV1 searchRepository() {
    CommerceCatalogSearchRepositoryV1 local = cachedSearchRepository;
    if (local != null) return local;

    synchronized (CatalogWiring.class) {
      if (cachedSearchRepository != null) return cachedSearchRepository;
      cachedSearchRepository =
          resolveSearchProvider() == CommerceCatalogSearchProvider.ALGOLIA
              ? algoliaSearchRepository()
              : openSearchRepository();
      return cachedSearchRepository;
    }
  }

  private static CommerceCatalogSearchProvider resolveSearchProvider() {
    String provider = COMMERCE_CATALOG_SEARCH_PROVIDER;
    if (provider == null || provider.isBlank()) {
      provider = isProd() ? "opensearch" : "algolia";
    }
    return CommerceCatalogSearchProvider.from(provider);
  }

  private static boolean isProd() {
    return "prod".equalsIgnoreCase(DEPLOY_ENV)
        || "production".equalsIgnoreCase(DEPLOY_ENV);
  }

  private static CommerceCatalogSearchRepositoryV1 algoliaSearchRepository() {
    return new AlgoliaCatalogSearchRepositoryImplV1(
        httpClient(),
        objectMapper(),
        requireNonBlank("ALGOLIA_APPLICATION_ID", ALGOLIA_APPLICATION_ID),
        requireNonBlank("ALGOLIA_SEARCH_API_KEY", ALGOLIA_SEARCH_API_KEY),
        requireNonBlank("COMMERCE_CATALOG_SEARCH_INDEX_NAME", COMMERCE_CATALOG_SEARCH_INDEX_NAME));
  }

  private static CommerceCatalogSearchRepositoryV1 openSearchRepository() {
    return new OpenSearchCatalogSearchRepositoryImplV1(
        openSearchClient(),
        requireNonBlank("COMMERCE_CATALOG_SEARCH_INDEX_NAME", COMMERCE_CATALOG_SEARCH_INDEX_NAME));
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

    synchronized (CatalogWiring.class) {
      if (cachedHttpClient != null) return cachedHttpClient;
      cachedHttpClient = HttpClient.newBuilder()
          .connectTimeout(Duration.ofSeconds(3))
          .build();
      return cachedHttpClient;
    }
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;

    synchronized (CatalogWiring.class) {
      if (cachedObjectMapper != null) return cachedObjectMapper;
      cachedObjectMapper = JsonMapperFactory.defaultMapper();
      return cachedObjectMapper;
    }
  }

  public static CommerceCatalogEventApplicationServiceV1 eventApplicationService(
      CommerceCatalogOutboxOutboundPortV1 commerceCatalogOutboxOutboundPort) {
    CommerceCatalogEventApplicationServiceV1 local = cachedEventApplicationService;
    if (local != null) return local;

    synchronized (CatalogWiring.class) {
      if (cachedEventApplicationService == null) {
        cachedEventApplicationService =
            new CommerceCatalogEventApplicationServiceImplV1(
                commandService(),
                commerceCatalogOutboxOutboundPort);
      }
      return cachedEventApplicationService;
    }
  }

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }
}
