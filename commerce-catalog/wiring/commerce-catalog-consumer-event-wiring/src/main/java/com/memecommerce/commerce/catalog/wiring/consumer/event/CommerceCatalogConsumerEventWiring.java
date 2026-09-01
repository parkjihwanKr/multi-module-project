package com.memecommerce.commerce.catalog.wiring.consumer.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.infra.consumer.event.repository.CommerceCatalogConsumerEventDdbAdapterV1;
import com.memecommerce.commerce.catalog.infra.consumer.event.schedule.CommerceCatalogSaleScheduleRegistrationService;
import com.memecommerce.commerce.catalog.infra.consumer.event.service.CommerceCatalogConsumerEventServiceImplV1;
import com.memecommerce.commerce.catalog.infra.consumer.event.validator.CommerceCatalogConsumerEventDdbValidator;
import com.memecommerce.commerce.catalog.infra.search.repository.NoOpCatalogSearchDocumentIndexer;
import com.memecommerce.commerce.catalog.infra.search.repository.OpenSearchCatalogDocumentRepositoryImplV1;
import com.memecommerce.commerce.catalog.port.consumer.event.service.CommerceCatalogConsumerEventServiceV1;
import com.memecommerce.commerce.catalog.port.search.service.CatalogSearchDocumentIndexOutboundPortV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.opensearch.client.OpenSearchClients;
import com.memecommerce.platform.aws.scheduler.SchedulerClients;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CommerceCatalogConsumerEventWiring {
  private CommerceCatalogConsumerEventWiring(){}
  private static final String COMMERCE_CATALOG_TABLE
      = Optional.ofNullable(System.getenv("CATALOG_TABLE"))
      .or(() -> Optional.ofNullable(System.getenv("COMMERCE_CATALOG_TABLE")))
      .orElse("memeowhub-commerce-catalog-dev");
  private static final String COMMERCE_CATALOG_OUTBOX_TABLE = requiredEnv("COMMERCE_CATALOG_OUTBOX_TABLE");
  private static final String SALE_SCHEDULE_QUEUE_ARN = requiredEnv("COMMERCE_CATALOG_SALE_SCHEDULE_QUEUE_ARN");
  private static final String SALE_SCHEDULE_QUEUE_URL = requiredEnv("COMMERCE_CATALOG_SALE_SCHEDULE_QUEUE_URL");
  private static final String SALE_SCHEDULER_ROLE_ARN = requiredEnv("COMMERCE_CATALOG_SCHEDULER_ROLE_ARN");
  private static final String SALE_SCHEDULE_GROUP = requiredEnv("COMMERCE_CATALOG_SALE_SCHEDULE_GROUP");
  private static final String OPENSEARCH_ENDPOINT = System.getenv("OPENSEARCH_ENDPOINT");
  private static final String SEARCH_INDEX_NAME = System.getenv("COMMERCE_CATALOG_SEARCH_INDEX_NAME");
  private static volatile CommerceCatalogConsumerEventServiceV1 cachedService;
  private static volatile CommerceCatalogConsumerEventDdbAdapterV1 cachedAdapter;
  private static volatile CommerceCatalogConsumerEventDdbValidator cachedValidator;
  private static volatile ObjectMapper cachedObjectMapper;

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static CommerceCatalogConsumerEventServiceV1 service(){
    CommerceCatalogConsumerEventServiceV1 local = cachedService;
    if (local != null) return local;
    synchronized (CommerceCatalogConsumerEventWiring.class) {
      if (cachedService == null) cachedService = new CommerceCatalogConsumerEventServiceImplV1(
          adapter(ddbClient()), clock(), objectMapper()
          , saleScheduleRegistrationService(), catalogSearchDocumentIndexer()
      );
      return cachedService;
    }
  }

  private static CommerceCatalogConsumerEventDdbAdapterV1 adapter(DynamoDbClient dynamoDbClient){
    CommerceCatalogConsumerEventDdbAdapterV1 local = cachedAdapter;
    if (local != null) return local;
    synchronized (CommerceCatalogConsumerEventWiring.class) {
      if (cachedAdapter == null) cachedAdapter = new CommerceCatalogConsumerEventDdbAdapterV1(
          COMMERCE_CATALOG_TABLE, COMMERCE_CATALOG_OUTBOX_TABLE, dynamoDbClient, validator()
      );
      return cachedAdapter;
    }
  }

  private static CommerceCatalogConsumerEventDdbValidator validator(){
    CommerceCatalogConsumerEventDdbValidator local = cachedValidator;
    if (local != null) return local;
    synchronized (CommerceCatalogConsumerEventWiring.class) {
      if (cachedValidator == null) cachedValidator = new CommerceCatalogConsumerEventDdbValidator();
      return cachedValidator;
    }
  }

  private static ObjectMapper objectMapper(){
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;
    synchronized (CommerceCatalogConsumerEventWiring.class) {
      if (cachedObjectMapper == null) cachedObjectMapper = JsonMapperFactory.defaultMapper();
      return cachedObjectMapper;
    }
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static CommerceCatalogSaleScheduleRegistrationService saleScheduleRegistrationService() {
    return new CommerceCatalogSaleScheduleRegistrationService(
        SchedulerClients.scheduler(), objectMapper(), new SqsEventPublisher(objectMapper()),
        SALE_SCHEDULE_QUEUE_ARN, SALE_SCHEDULE_QUEUE_URL, SALE_SCHEDULER_ROLE_ARN,
        SALE_SCHEDULE_GROUP, clock());
  }

  private static CatalogSearchDocumentIndexOutboundPortV1 catalogSearchDocumentIndexer() {
    if (OPENSEARCH_ENDPOINT == null || OPENSEARCH_ENDPOINT.isBlank()
        || SEARCH_INDEX_NAME == null || SEARCH_INDEX_NAME.isBlank()) {
      return new NoOpCatalogSearchDocumentIndexer();
    }

    return new OpenSearchCatalogDocumentRepositoryImplV1(
        OpenSearchClients.createServerless(
            OPENSEARCH_ENDPOINT,
            Optional.ofNullable(System.getenv("AWS_REGION")).orElse("ap-northeast-2")),
        SEARCH_INDEX_NAME,
        objectMapper());
  }

  private static String requiredEnv(String name) {
    return Optional.ofNullable(System.getenv(name))
        .filter(value -> !value.isBlank())
        .orElseThrow(() -> new IllegalStateException("Missing required env: " + name));
  }
}
