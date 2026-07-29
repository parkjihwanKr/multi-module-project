package com.memecommerce.product.lambda.stream.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue;
import com.memecommerce.product.contract.app.ProductSchedulerEventApplicationServiceV1;
import com.memecommerce.product.wiring.stream.event.ProductStreamEventWiring;
import java.util.Map;

public class ProductSaleScheduleRegistrationHandler implements RequestHandler<DynamodbEvent, Void> {
  private final ProductSchedulerEventApplicationServiceV1 applicationService;

  public ProductSaleScheduleRegistrationHandler() {
    this(ProductStreamEventWiring.applicationService());
  }

  public ProductSaleScheduleRegistrationHandler(ProductSchedulerEventApplicationServiceV1 applicationService) {
    this.applicationService = applicationService;
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    if (event == null || event.getRecords() == null) return null;
    for (DynamodbEvent.DynamodbStreamRecord record : event.getRecords()) {
      if (record == null || !"INSERT".equals(record.getEventName())) continue;
      Map<String, AttributeValue> image =
          record.getDynamodb() == null ? null : record.getDynamodb().getNewImage();
      String eventType = image == null ? null : value(image, "eventType");
      if (!"PRODUCT_APPROVED".equals(eventType) && !"PRODUCT_SALE_WINDOW_UPDATED".equals(eventType)) continue;
      String productId = value(image, "productId");
      if (productId != null && !productId.isBlank()) {
        applicationService.register(productId);
      }
    }
    return null;
  }

  private static String value(Map<String, com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue> item, String key) {
    return item.get(key) == null ? null : item.get(key).getS();
  }
}
