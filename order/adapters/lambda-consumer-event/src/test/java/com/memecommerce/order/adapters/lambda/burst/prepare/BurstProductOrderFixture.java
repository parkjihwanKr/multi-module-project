package com.memecommerce.order.adapters.lambda.burst.prepare;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.order.app.burst.prepare.BurstPrepareProductOrderApplicationServiceImplV1;
import com.memecommerce.order.app.burst.prepare.policy.BurstPrepareProductOrderPolicy;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.inventory.infra.export.repository.InventoryOrderTxnDdbAdapterV1;
import com.memecommerce.inventory.infra.export.service.InventoryOrderTxnOutboundPortImplV1;
import com.memecommerce.product.port.export.snapshot.BurstProductSalesSnapshot;
import com.memecommerce.order.infra.burst.prepare.service.BurstPrepareProductOrderServiceImplV1;
import com.memecommerce.order.infra.ddb.repository.OrderLineDdbAdapterV1;
import com.memecommerce.order.infra.prepare.queue.ProductOrderMessageServiceImplV1;
import com.memecommerce.order.infra.prepare.queue.ProductOrderQueueAdapter;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.export.snapshot.ProductSalesSnapshot;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Assertions;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.CancellationReason;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.PutItemResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageResponse;

public final class BurstProductOrderFixture {
   public static final Instant NOW = Instant.parse("2026-10-10T01:00:00Z");
   public final Map<String, Map<String, Map<String, AttributeValue>>> rows = new ConcurrentHashMap<>();
   public final Map<String, Integer> counts = new HashMap<>();
   public final List<SQSEvent.SQSMessage> messages = Collections.synchronizedList(new ArrayList<>());
   public final ProductQueryOutboundPortV1 products = Mockito.mock(ProductQueryOutboundPortV1.class);
   public final UserQueryOutboundPortV1 users = Mockito.mock(UserQueryOutboundPortV1.class);
   public final Context context = Mockito.mock(Context.class);
   public final DynamoDbClient ddb = Mockito.mock(DynamoDbClient.class);
   public final ProductOrderQueueAdapter queue;
   public final BurstPrepareOrderLineHandler handler;
   public final ConsumeBurstProductOrderQueueHandler consumer;
   public final BurstPrepareProductOrderApplicationServiceImplV1 service;
   public int available;
   public int reserved;
   public int committedOrders;
   public int consumed;

   public BurstProductOrderFixture(int stock) {
      this.available = stock;
      SqsClient sqs = Mockito.mock(SqsClient.class);
      for (String table : List.of("receipts", "orders", "reservations", "outbox", "burst-products", "campaigns")) {
        rows.put(table, new ConcurrentHashMap<>());
      }
      (this.rows.get("burst-products")).put("product-a", Map.of("id", AttributeValue.fromS("product-a"), "campaignId", AttributeValue.fromS("campaign-a"), "saleStartAt", AttributeValue.fromN(Long.toString(NOW.minusSeconds(60L).toEpochMilli())), "saleEndAt", AttributeValue.fromN(Long.toString(NOW.plusSeconds(3600L).toEpochMilli()))));
      (this.rows.get("campaigns")).put("CAMPAIGN#campaign-a", Map.of("id", AttributeValue.fromS("CAMPAIGN#campaign-a"), "campaignStatus", AttributeValue.fromS("OPEN")));
      Mockito.when(this.ddb.getItem(ArgumentMatchers.any(GetItemRequest.class))).thenAnswer((invocation) -> {
         GetItemRequest request = invocation.getArgument(0);
         return GetItemResponse.builder().item((this.rows.get(request.tableName())).getOrDefault((request.key().values().iterator().next()).s(), Map.of())).build();
      });
      Mockito.when(this.ddb.putItem(ArgumentMatchers.any(PutItemRequest.class))).thenAnswer((invocation) -> {
         PutItemRequest request = invocation.getArgument(0);
         if ((this.rows.get(request.tableName())).putIfAbsent((request.item().get("requestId")).s(), new ConcurrentHashMap<>(request.item())) != null) {
            throw ConditionalCheckFailedException.builder().build();
         } else {
            return PutItemResponse.builder().build();
         }
      });
      Mockito.when(this.ddb.updateItem(ArgumentMatchers.any(UpdateItemRequest.class))).thenAnswer((invocation) -> {
         UpdateItemRequest request = invocation.getArgument(0);
         if ("orders".equals(request.tableName())) {
            return this.claim(request);
         } else {
            Map<String, AttributeValue> row = (this.rows.get(request.tableName())).get((request.key().get("requestId")).s());
            Map<String, AttributeValue> values = request.expressionAttributeValues();
            if (values.containsKey(":next")) {
               row.put("status", values.get(":next"));
               row.put(request.expressionAttributeNames().get("#result"), values.get(":value"));
            } else if (values.containsKey(":queued")) {
               row.put("status", values.get(":queued"));
            }

            return UpdateItemResponse.builder().build();
         }
      });
      Mockito.when(sqs.sendMessage(ArgumentMatchers.any(SendMessageRequest.class))).thenAnswer((invocation) -> {
         SendMessageRequest request = invocation.getArgument(0);
         Assertions.assertEquals("product-a", request.messageGroupId());
         SQSEvent.SQSMessage message = new SQSEvent.SQSMessage();
         message.setMessageId(request.messageDeduplicationId());
         message.setBody(request.messageBody());
         message.setAttributes(Map.of("ApproximateReceiveCount", "1"));
         this.messages.add(message);
         return SendMessageResponse.builder().messageId(message.getMessageId()).build();
      });
      Mockito.when(this.ddb.transactWriteItems(ArgumentMatchers.any(TransactWriteItemsRequest.class))).thenAnswer((invocation) -> {
         return this.commit(invocation.getArgument(0));
      });
      Mockito.when(this.products.getOnSalesSnapshot(ArgumentMatchers.any())).thenReturn(ProductSalesSnapshot.of("product-a", "seller", "상품", "상품 설명", new BigDecimal("100"), "ON_SALE", NOW.minusSeconds(60L), NOW.plusSeconds(3600L)));
      Mockito.when(this.products.getBurstSalesSnapshot(ArgumentMatchers.any())).thenAnswer(invocation ->
          new BurstProductSalesSnapshot(this.products.getOnSalesSnapshot(invocation.getArgument(0)), "campaign-a"));
      Mockito.when(this.context.getAwsRequestId()).thenReturn("local-request");
      Mockito.when(this.context.getRemainingTimeInMillis()).thenReturn(30000);
      this.queue = Mockito.spy(new ProductOrderQueueAdapter(this.ddb, sqs, JsonMapperFactory.defaultMapper(), "receipts", "fifo", Clock.fixed(NOW, ZoneOffset.UTC)));
      this.service = new BurstPrepareProductOrderApplicationServiceImplV1(this.queue, new BurstPrepareProductOrderServiceImplV1(new OrderLineDdbAdapterV1(this.ddb, "orders", "outbox", "reservations", "campaigns"), new OrderFactory(), Clock.fixed(NOW, ZoneOffset.UTC)), this.products, this.users, new BurstPrepareProductOrderPolicy(), Clock.fixed(NOW, ZoneOffset.UTC), 2, 1, new ProductOrderMessageServiceImplV1(JsonMapperFactory.defaultMapper()), new InventoryOrderTxnOutboundPortImplV1(new InventoryOrderTxnDdbAdapterV1(this.ddb, "inventory", null, null)));
      this.handler = new BurstPrepareOrderLineHandler(this.service, null);
      this.consumer = new ConsumeBurstProductOrderQueueHandler(this.service);
   }

  synchronized TransactWriteItemsResponse commit(TransactWriteItemsRequest request) {
    var tx = request.transactItems();
    if (tx.get(0).update() != null && "orders".equals(tx.get(0).update().tableName())
        && tx.get(0).update().expressionAttributeValues().containsKey(":next")) return finish(request);
    var quotaItem = tx.stream().filter(item -> item.update() != null
        && item.update().expressionAttributeValues().containsKey(":limit")).findFirst().orElseThrow();
    var quota = quotaItem.update();
    Assertions.assertEquals("orders", quota.tableName());
    Assertions.assertEquals("attribute_not_exists(#count) OR #count < :limit", quota.conditionExpression());
    String quotaId = quota.key().get("id").s();
    var stockItem = tx.stream().filter(item -> item.update() != null
        && "inventory".equals(item.update().tableName())).findFirst().orElseThrow();
    int quantity = Integer.parseInt(stockItem.update().expressionAttributeValues().get(":qty").n());
    int limit = Integer.parseInt(quota.expressionAttributeValues().get(":limit").n());
    if (counts.getOrDefault(quotaId, 0) >= limit) throw canceled(tx.size(), tx.indexOf(quotaItem));
    if (available < quantity) throw canceled(tx.size(), tx.indexOf(stockItem));
    for (var item : tx) {
      if (item.put() == null) continue;
      var put = item.put();
      String key = "reservations".equals(put.tableName()) ? "orderId" : "id";
      rows.get(put.tableName()).put(put.item().get(key).s(), new ConcurrentHashMap<>(put.item()));
    }
    counts.merge(quotaId, 1, Integer::sum);
    available -= quantity;
    reserved += quantity;
    committedOrders++;
    return TransactWriteItemsResponse.builder().build();
  }

  private synchronized UpdateItemResponse claim(UpdateItemRequest request) {
    var row = rows.get("orders").get(request.key().get("id").s());
    var values = request.expressionAttributeValues();
    if (row == null || !values.get(":sub").equals(row.get("orderedSub"))
        || !values.get(":pending").equals(row.get("status"))
        || Long.parseLong(row.get("expiresAt").n()) <= Long.parseLong(values.get(":now").n()))
      throw ConditionalCheckFailedException.builder().build();
    row.put("status", values.get(":confirming"));
    row.put("confirmKey", values.get(":key"));
    row.put("confirmPaymentKey", values.get(":paymentKey"));
    row.put("confirmProvider", values.get(":provider"));
    row.put("confirmCurrency", values.get(":currency"));
    row.put("updatedAt", values.get(":now"));
    row.put("ver", AttributeValue.fromN(Long.toString(Long.parseLong(row.get("ver").n()) + 1)));
    return UpdateItemResponse.builder().build();
  }

  private synchronized TransactWriteItemsResponse finish(TransactWriteItemsRequest request) {
    var tx = request.transactItems();
    var orderUpdate = tx.get(0).update();
    var row = rows.get("orders").get(orderUpdate.key().get("id").s());
    var values = orderUpdate.expressionAttributeValues();
    if (row == null || !values.get(":confirming").equals(row.get("status"))
        || !values.get(":key").equals(row.get("confirmKey"))) throw canceled(tx.size(), 0);
    int quantity = 0;
    for (var item : tx) {
      var update = item.update();
      if ("inventory".equals(update.tableName())) {
        quantity += Integer.parseInt(update.expressionAttributeValues().get(":qty").n());
        if (reserved < quantity) throw canceled(tx.size(), tx.indexOf(item));
      } else if ("reservations".equals(update.tableName())) {
        var reservation = rows.get("reservations").get(update.key().get("orderId").s());
        var attributes = update.expressionAttributeValues();
        if (reservation == null || !attributes.get(":held").equals(reservation.get("status"))
            || !attributes.get(":product").equals(reservation.get("productId"))
            || !attributes.get(":qty").equals(reservation.get("quantity")))
          throw canceled(tx.size(), tx.indexOf(item));
      }
    }
    boolean paid = "PAID".equals(values.get(":next").s());
    reserved -= quantity;
    if (paid) consumed += quantity;
    else available += quantity;
    for (var item : tx) {
      var update = item.update();
      if ("inventory".equals(update.tableName())) continue;
      var attributes = update.expressionAttributeValues();
      String id = update.key().values().iterator().next().s();
      var target = rows.get(update.tableName()).computeIfAbsent(id, ignored -> new ConcurrentHashMap<>());
      if (attributes.containsKey(":next")) target.put("status", attributes.get(":next"));
      else if (update.expressionAttributeNames().containsKey("#next")) {
        String field = update.expressionAttributeNames().get("#next");
        target.put(field, AttributeValue.fromN(Long.toString(
            Long.parseLong(target.getOrDefault(field, AttributeValue.fromN("0")).n()) + 1)));
      }
      target.put("updatedAt", attributes.get(":now"));
      if (attributes.containsKey(":one")) target.put("ver", AttributeValue.fromN(Long.toString(
          Long.parseLong(target.getOrDefault("ver", AttributeValue.fromN("0")).n()) + 1)));
      if ("reservations".equals(update.tableName())) {
        if (paid) target.remove("ttl");
        else target.put("ttl", attributes.get(":ttl"));
      }
    }
    return TransactWriteItemsResponse.builder().build();
  }

   static TransactionCanceledException canceled(int size, int failed) {
      List<CancellationReason> reasons = new ArrayList<>();

      for(int i = 0; i < size; ++i) {
         reasons.add(CancellationReason.builder().code(i == failed ? "ConditionalCheckFailed" : "None").build());
      }

      return TransactionCanceledException.builder().cancellationReasons(reasons).build();
   }

   public SQSEvent batch(List<SQSEvent.SQSMessage> messages) {
      SQSEvent event = new SQSEvent();
      event.setRecords(new ArrayList<>(messages));
      return event;
   }

   public void drain() {
      for(int offset = 0; offset < this.messages.size(); offset += 10) {
         Assertions.assertTrue(this.consumer.handleRequest(this.batch(this.messages.subList(offset, Math.min(offset + 10, this.messages.size()))), this.context).getBatchItemFailures().isEmpty());
      }

   }

   public static APIGatewayV2HTTPEvent event(String sub, String key, int quantity) {
      APIGatewayV2HTTPEvent event = new APIGatewayV2HTTPEvent();
      event.setBody("{\"productId\":\"product-a\",\"unitPrice\":\"100\",\"quantity\":" + quantity + ",\"useProfileShippingInfo\":false,\"recipientName\":\"수령인\",\"recipientPhoneNumber\":\"01012345678\",\"recipientAddress\":\"서울\"}");
      event.setHeaders(Map.of("Idempotency-Key", key));
      APIGatewayV2HTTPEvent.RequestContext.Authorizer.JWT jwt = new APIGatewayV2HTTPEvent.RequestContext.Authorizer.JWT();
      jwt.setClaims(Map.of("sub", sub));
      APIGatewayV2HTTPEvent.RequestContext.Authorizer auth = new APIGatewayV2HTTPEvent.RequestContext.Authorizer();
      auth.setJwt(jwt);
      APIGatewayV2HTTPEvent.RequestContext context = new APIGatewayV2HTTPEvent.RequestContext();
      context.setAuthorizer(auth);
      event.setRequestContext(context);
      return event;
   }
}
