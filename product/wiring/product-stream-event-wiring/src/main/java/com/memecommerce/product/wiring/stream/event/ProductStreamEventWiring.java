package com.memecommerce.product.wiring.stream.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.scheduler.SchedulerClients;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.product.app.stream.event.ProductSchedulerEventApplicationServiceImplV1;
import com.memecommerce.product.contract.app.ProductSchedulerEventApplicationServiceV1;
import com.memecommerce.product.infra.stream.event.ProductSaleScheduleRegistrationServiceImplV1;
import com.memecommerce.product.infra.stream.event.ProductStreamEventServiceImplV1;
import com.memecommerce.product.infra.stream.event.repository.ProductSaleScheduleDdbAdapterV1;
import com.memecommerce.product.port.stream.event.service.ProductSaleScheduleRegistrationServiceV1;
import com.memecommerce.product.port.stream.event.service.ProductStreamEventServiceV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class ProductStreamEventWiring {
  private ProductStreamEventWiring(){}
  private static final String PRODUCT_TABLE
      = Optional.ofNullable(System.getenv("PRODUCTS_TABLE"))
      .orElse("memeowhub-products");
  private static final String PRODUCT_SALE_SCHEDULE_QUEUE_ARN
      = Optional.ofNullable(System.getenv("PRODUCT_SALE_SCHEDULE_QUEUE_ARN"))
      .orElseThrow(() -> new IllegalStateException(
          "Missing required env: PRODUCT_SALE_SCHEDULE_QUEUE_ARN"));
  private static final String PRODUCT_SALE_SCHEDULE_QUEUE_URL
      = Optional.ofNullable(System.getenv("PRODUCT_SALE_SCHEDULE_QUEUE_URL"))
      .orElseThrow(() -> new IllegalStateException(
          "Missing required env: PRODUCT_SALE_SCHEDULE_QUEUE_URL"));
  private static final String PRODUCT_STREAM_EVENT_QUEUE_URL =
      Optional.ofNullable(System.getenv("PRODUCT_STREAM_EVENT_QUEUE_URL"))
          .orElse("product.stream.event.fifo");
  private static final String PRODUCT_SALE_SCHEDULER_ROLE_ARN
      = Optional.ofNullable(System.getenv("PRODUCT_SALE_SCHEDULER_ROLE_ARN"))
      .orElseThrow(() -> new IllegalStateException(
          "Missing required env: PRODUCT_SALE_SCHEDULER_ROLE_ARN"));
  private static final String PRODUCT_SALE_SCHEDULE_GROUP
      = Optional.ofNullable(System.getenv("PRODUCT_SALE_SCHEDULE_GROUP"))
      .orElseThrow(() -> new IllegalStateException(
          "Missing required env: PRODUCT_SALE_SCHEDULE_GROUP"));
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile ProductSchedulerEventApplicationServiceV1 cachedApplicationService;
  private static volatile ProductStreamEventServiceV1 cachedStreamService;
  private static volatile ProductSaleScheduleRegistrationServiceV1 cachedSchedulerService;
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;
    synchronized (ProductStreamEventWiring.class) {
      if (cachedObjectMapper == null) cachedObjectMapper = JsonMapperFactory.defaultMapper();
      return cachedObjectMapper;
    }
  }

  public static ProductSchedulerEventApplicationServiceV1 applicationService(){
    ProductSchedulerEventApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (ProductStreamEventWiring.class) {
      if (cachedApplicationService == null) {
        DynamoDbClient dynamoDbClient = dynamoDbClient();
        cachedApplicationService = new ProductSchedulerEventApplicationServiceImplV1(
            schedulerService(dynamoDbClient));
      }
      return cachedApplicationService;
    }
  }

  public static ProductStreamEventServiceV1 streamService(){
    ProductStreamEventServiceV1 local = cachedStreamService;
    if (local != null) return local;

    synchronized (ProductStreamEventWiring.class) {
      if (cachedStreamService == null) {
        cachedStreamService = new ProductStreamEventServiceImplV1(
            new SqsEventPublisher(objectMapper()),
            PRODUCT_STREAM_EVENT_QUEUE_URL
        );
      }
      return cachedStreamService;
    }
  }

  private static ProductSaleScheduleRegistrationServiceV1 schedulerService(DynamoDbClient dynamoDbClient) {
    ProductSaleScheduleRegistrationServiceV1 local = cachedSchedulerService;
    if (local != null) return local;

    synchronized (ProductStreamEventWiring.class) {
      if (cachedSchedulerService == null) {
        cachedSchedulerService = new ProductSaleScheduleRegistrationServiceImplV1(
            adapter(dynamoDbClient),
            SchedulerClients.scheduler(),
            objectMapper(),
            new SqsEventPublisher(objectMapper()),
            PRODUCT_SALE_SCHEDULE_QUEUE_ARN,
            PRODUCT_SALE_SCHEDULE_QUEUE_URL,
            PRODUCT_SALE_SCHEDULER_ROLE_ARN,
            PRODUCT_SALE_SCHEDULE_GROUP,
            clock());
      }
      return cachedSchedulerService;
    }
  }

  private static ProductSaleScheduleDdbAdapterV1 adapter(DynamoDbClient dynamoDbClient){
    return new ProductSaleScheduleDdbAdapterV1(dynamoDbClient, PRODUCT_TABLE);
  }

  public static DynamoDbClient dynamoDbClient() {
    return AwsDdbClients.ddbClient();
  }
}
