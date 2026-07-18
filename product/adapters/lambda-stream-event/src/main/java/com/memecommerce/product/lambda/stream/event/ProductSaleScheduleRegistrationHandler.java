package com.memecommerce.product.lambda.stream.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.scheduler.SchedulerClients;
import com.memecommerce.platform.json.JsonMapperFactory;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.scheduler.model.ActionAfterCompletion;
import software.amazon.awssdk.services.scheduler.model.CreateScheduleRequest;
import software.amazon.awssdk.services.scheduler.model.FlexibleTimeWindowMode;
import software.amazon.awssdk.services.scheduler.model.FlexibleTimeWindow;
import software.amazon.awssdk.services.scheduler.model.Target;

public class ProductSaleScheduleRegistrationHandler implements RequestHandler<DynamodbEvent, Void> {
  private static final DateTimeFormatter AT_FORMAT =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss").withZone(ZoneOffset.UTC);
  private final String productsTable = System.getenv("PRODUCTS_TABLE");
  private final String queueArn = System.getenv("PRODUCT_SALE_SCHEDULE_QUEUE_ARN");
  private final String roleArn = System.getenv("PRODUCT_SALE_SCHEDULER_ROLE_ARN");
  private final String groupName = System.getenv("PRODUCT_SALE_SCHEDULE_GROUP");

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    if (event == null || event.getRecords() == null) return null;
    for (DynamodbEvent.DynamodbStreamRecord record : event.getRecords()) {
      Map<String, com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue> image =
          record.getDynamodb() == null ? null : record.getDynamodb().getNewImage();
      String eventType = image == null ? null : value(image, "eventType");
      if (!"PRODUCT_APPROVED".equals(eventType) && !"PRODUCT_SALE_WINDOW_UPDATED".equals(eventType)) continue;
      register(value(image, "productId"));
    }
    return null;
  }

  private void register(String productId) {
    if (productId == null || productsTable == null || queueArn == null || roleArn == null || groupName == null) return;
    Map<String, software.amazon.awssdk.services.dynamodb.model.AttributeValue> item = AwsDdbClients.ddbClient()
        .getItem(GetItemRequest.builder().tableName(productsTable)
            .key(Map.of("id", software.amazon.awssdk.services.dynamodb.model.AttributeValue.fromS(productId))).consistentRead(true).build()).item();
    if (item == null || item.isEmpty() || item.get("saleStartAt") == null || item.get("saleEndAt") == null) return;
    Instant start = Instant.ofEpochMilli(Long.parseLong(item.get("saleStartAt").n()));
    Instant end = Instant.ofEpochMilli(Long.parseLong(item.get("saleEndAt").n()));
    Instant now = Instant.now();
    if (start.isAfter(now)) put(productId, "START", start, end);
    if (end.isAfter(now)) put(productId, "END", start, end);
  }

  private void put(String productId, String action, Instant start, Instant end) {
    Instant at = "START".equals(action) ? start : end;
    String input = JsonMapperFactory.defaultMapper().valueToTree(Map.of(
        "type", "PRODUCT_SALE_SCHEDULE", "productId", productId, "action", action,
        "saleStartAt", start.toString(), "saleEndAt", end.toString())).toString();
    CreateScheduleRequest request = CreateScheduleRequest.builder()
        .name("product-" + productId + "-sale-" + action.toLowerCase())
        .groupName(groupName).scheduleExpression("at(" + AT_FORMAT.format(at) + ")")
        .flexibleTimeWindow(FlexibleTimeWindow.builder().mode(FlexibleTimeWindowMode.OFF).build())
        .actionAfterCompletion(ActionAfterCompletion.DELETE)
        .target(Target.builder().arn(queueArn).roleArn(roleArn).input(input).build()).build();
    try { SchedulerClients.scheduler().createSchedule(request); }
    catch (software.amazon.awssdk.services.scheduler.model.ConflictException e) {
      SchedulerClients.scheduler().deleteSchedule(builder -> builder.name(request.name()).groupName(groupName));
      SchedulerClients.scheduler().createSchedule(request);
    }
  }

  private static String value(Map<String, com.amazonaws.services.lambda.runtime.events.models.dynamodb.AttributeValue> item, String key) {
    return item.get(key) == null ? null : item.get(key).getS();
  }
}
