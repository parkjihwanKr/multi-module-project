package com.memecommerce.commerce.catalog.wiring.consumer.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.commerce.catalog.infra.consumer.event.repository.CommerceCatalogConsumerEventDdbAdapterV1;
import com.memecommerce.commerce.catalog.infra.consumer.event.schedule.CommerceCatalogSaleScheduleRegistrationService;
import com.memecommerce.commerce.catalog.infra.consumer.event.service.CommerceCatalogConsumerEventServiceImplV1;
import com.memecommerce.commerce.catalog.infra.consumer.event.validator.CommerceCatalogConsumerEventDdbValidator;
import com.memecommerce.commerce.catalog.port.consumer.event.service.CommerceCatalogConsumerEventServiceV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.scheduler.SchedulerClients;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.wiring.LazyWiring;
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
  private static final LazyWiring<CommerceCatalogConsumerEventServiceV1> cachedService =
      new LazyWiring<>(CommerceCatalogConsumerEventWiring.class);
  private static final LazyWiring<CommerceCatalogConsumerEventDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(CommerceCatalogConsumerEventWiring.class);
  private static final LazyWiring<CommerceCatalogConsumerEventDdbValidator> cachedValidator =
      new LazyWiring<>(CommerceCatalogConsumerEventWiring.class);
  private static final LazyWiring<ObjectMapper> cachedObjectMapper =
      new LazyWiring<>(CommerceCatalogConsumerEventWiring.class);

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static CommerceCatalogConsumerEventServiceV1 service() {
    return cachedService.get(
        () ->
            new CommerceCatalogConsumerEventServiceImplV1(
                adapter(ddbClient()), clock(), objectMapper(), saleScheduleRegistrationService()));
  }

  private static CommerceCatalogConsumerEventDdbAdapterV1 adapter(DynamoDbClient dynamoDbClient) {
    return cachedAdapter.get(
        () ->
            new CommerceCatalogConsumerEventDdbAdapterV1(
                COMMERCE_CATALOG_TABLE,
                COMMERCE_CATALOG_OUTBOX_TABLE,
                dynamoDbClient,
                validator()));
  }

  private static CommerceCatalogConsumerEventDdbValidator validator() {
    return cachedValidator.get(() -> new CommerceCatalogConsumerEventDdbValidator());
  }

  private static ObjectMapper objectMapper() {
    return cachedObjectMapper.get(() -> JsonMapperFactory.defaultMapper());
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

  private static String requiredEnv(String name) {
    return Optional.ofNullable(System.getenv(name))
        .filter(value -> !value.isBlank())
        .orElseThrow(() -> new IllegalStateException("Missing required env: " + name));
  }
}
