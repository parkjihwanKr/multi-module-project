package com.memecommerce.product.lambda.stream.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.platform.aws.scheduler.SchedulerClients;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.product.infra.stream.event.ProductSaleScheduleRegistrationServiceImplV1;
import com.memecommerce.product.infra.stream.event.repository.ProductSaleScheduleDdbAdapterV1;
import com.memecommerce.product.port.stream.event.service.ProductSaleScheduleRegistrationServiceV1;
import com.memecommerce.product.port.stream.event.usecase.command.RegisterProductSaleScheduleCommand;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import java.time.Clock;
import java.util.Map;

public class ProductSaleScheduleRegistrationHandler implements RequestHandler<DynamodbEvent, Void> {
  private final ProductSaleScheduleRegistrationServiceV1 service;

  public ProductSaleScheduleRegistrationHandler() {
    this(defaultService());
  }

  public ProductSaleScheduleRegistrationHandler(ProductSaleScheduleRegistrationServiceV1 service) {
    this.service = service;
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    if (event == null || event.getRecords() == null) return null;
    for (DynamodbEvent.DynamodbStreamRecord record : event.getRecords()) {
      Map<String, com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue> image =
          record.getDynamodb() == null ? null : record.getDynamodb().getNewImage();
      String eventType = image == null ? null : value(image, "eventType");
      if (!"PRODUCT_APPROVED".equals(eventType) && !"PRODUCT_SALE_WINDOW_UPDATED".equals(eventType)) continue;
      String productId = value(image, "productId");
      if (productId != null && !productId.isBlank()) {
        service.register(RegisterProductSaleScheduleCommand.of(productId));
      }
    }
    return null;
  }

  private static ProductSaleScheduleRegistrationServiceV1 defaultService() {
    return new ProductSaleScheduleRegistrationServiceImplV1(
        new ProductSaleScheduleDdbAdapterV1(
            AwsDdbClients.ddbClient(),
            System.getenv("PRODUCTS_TABLE")),
        SchedulerClients.scheduler(),
        JsonMapperFactory.defaultMapper(),
        System.getenv("PRODUCT_SALE_SCHEDULE_QUEUE_ARN"),
        System.getenv("PRODUCT_SALE_SCHEDULER_ROLE_ARN"),
        System.getenv("PRODUCT_SALE_SCHEDULE_GROUP"),
        Clock.systemUTC());
  }

  private static String value(Map<String, com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue> item, String key) {
    return item.get(key) == null ? null : item.get(key).getS();
  }
}
