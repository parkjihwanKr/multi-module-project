package com.memecommerce.order.infra.repository;

import com.memecommerce.order.domain.entity.OrderTerminationReason;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.repository.OrderAtomicRepositoryV1;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class OrderAtomicRepositoryImplV1 implements OrderAtomicRepositoryV1 {

  private final String orderTable;
  private final DynamoDbClient dynamoDbClient;

  public OrderAtomicRepositoryImplV1(String orderTable, DynamoDbClient dynamoDbClient){
    this.orderTable = orderTable;
    this.dynamoDbClient = dynamoDbClient;
  }

  @Override
  public Optional<Order> findById(String id){
    return null;
  }

  @Override
  public Optional<Order> findByIdempotencyKey(String idempotencyKey) {
    return null;
  }

  @Override
  public Order updatePaidStatus(String orderId) {
    if (orderId == null || orderId.isEmpty())
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);

    UpdateItemRequest req = UpdateItemRequest.builder()
        .tableName(orderTable)
        .key(pk(orderId))
        .updateExpression("SET #status = :status")
        .conditionExpression("attribute_exists(id)")
        .expressionAttributeNames(Map.of("#status", "status"))
        .expressionAttributeValues(Map.of(
            ":status", AttributeValue.fromS(OrderStatus.PAID.getCode())))
        .returnValues(ReturnValue.ALL_NEW)
        .build();

    try {
      UpdateItemResponse res = dynamoDbClient.updateItem(req);
      return mapToOrder(res.attributes());
    }catch (ConditionalCheckFailedException ccfe) {
      throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    }
  }

  private Map<String, AttributeValue> pk(String orderId) {
    Map<String, AttributeValue> key = new HashMap<>();
    key.put("orderId", AttributeValue.fromS(orderId));
    return key;
  }

  private Order mapToOrder(Map<String, AttributeValue> attrs) {
    if (attrs == null || attrs.isEmpty())
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);

    String id = getS(attrs, "id");
    if (id == null || id.isBlank())
      throw new OrderCustomException(OrderExceptionCode.NOT_FOUND);

    String productId = getS(attrs, "productId");
    BigDecimal price = getBigDecimal(attrs, "price");
    BigDecimal totalPrice = getBigDecimal(attrs, "totalPrice");
    Long quantity = getNLong(attrs, "quantity");

    String statusCode = getS(attrs, "status");
    OrderStatus status = parseOrderStatus(statusCode);

    Instant createdAt = getInstantEpochMillis(attrs, "createdAt");
    Instant updatedAt = getInstantEpochMillis(attrs, "updatedAt");
    Instant paidAt = getInstantEpochMillis(attrs, "paidAt");

    Long ver = getNLong(attrs, "ver");
    String orderedSub = getS(attrs, "orderedSub");

    // product snapshot
    String productOwnerSub = getS(attrs, "productOwnerSub");
    String productOwnerNickname = getS(attrs, "productOwnerNickname");
    String productCoverImageKey = getS(attrs, "productCoverImageKey");
    String productName = getS(attrs, "productName");
    String productDescription = getS(attrs, "productDescription");

    String idempotencyKey = getS(attrs, "idempotencyKey");

    Instant cancelledAt = getInstantEpochMillis(attrs, "cancelledAt");
    String cancelReasonCode = getS(attrs, "cancelReason");
    OrderTerminationReason cancelReason = parseCancelReason(cancelReasonCode);

    Boolean isDeleted = getBool(attrs, "isDeleted");

    // shipping
    String recipientName = getS(attrs, "recipientName");
    String recipientPhoneNumber = getS(attrs, "recipientPhoneNumber");
    String recipientAddress = getS(attrs, "recipientAddress");
    String shippingMemo = getS(attrs, "shippingMemo");

    return Order.Builder.builder()
        .id(id)
        .productId(productId)
        .price(price)
        .totalPrice(totalPrice)
        .quantity(quantity)
        .status(status)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .paidAt(paidAt)
        .ver(ver)
        .orderedSub(orderedSub)
        .productOwnerSub(productOwnerSub)
        .productOwnerNickname(productOwnerNickname)
        .productCoverImageKey(productCoverImageKey)
        .productName(productName)
        .productDescription(productDescription)
        .idempotencyKey(idempotencyKey)
        .cancelledAt(cancelledAt)
        .cancelReason(cancelReason)
        .isDeleted(isDeleted)
        .recipientName(recipientName)
        .recipientPhoneNumber(recipientPhoneNumber)
        .recipientAddress(recipientAddress)
        .shippingMemo(shippingMemo)
        .build();
  }

  private static String getS(Map<String, AttributeValue> attrs, String key) {
    AttributeValue v = attrs.get(key);
    if (v == null) return null;
    String s = v.s();
    return (s == null || s.isBlank()) ? null : s;
  }

  private static Long getNLong(Map<String, AttributeValue> attrs, String key) {
    AttributeValue v = attrs.get(key);
    if (v == null || v.n() == null || v.n().isBlank()) return null;
    try { return Long.parseLong(v.n()); }
    catch (NumberFormatException e) { return null; }
  }

  private static BigDecimal getBigDecimal(Map<String, AttributeValue> attrs, String key) {
    AttributeValue v = attrs.get(key);
    if (v == null || v.n() == null || v.n().isBlank()) return null;
    try { return new BigDecimal(v.n()); }
    catch (NumberFormatException e) { return null; }
  }

  private static Instant getInstantEpochMillis(Map<String, AttributeValue> attrs, String key) {
    Long ms = getNLong(attrs, key);
    return ms == null ? null : Instant.ofEpochMilli(ms);
  }

  private static Boolean getBool(Map<String, AttributeValue> attrs, String key) {
    AttributeValue v = attrs.get(key);
    if (v == null) return null;
    return v.bool(); // null 가능
  }

  private static OrderStatus parseOrderStatus(String code) {
    if (code == null || code.isBlank()) return null;
    // 프로젝트에 fromCode/ofCode가 있으면 그걸로 바꾸면 됨
    // 예: return OrderStatus.fromCode(code);
    try {
      return OrderStatus.valueOf(code);
    } catch (Exception ignore) {
      return null;
    }
  }

  private static OrderTerminationReason parseCancelReason(String code) {
    if (code == null || code.isBlank()) return null;
    // 프로젝트에 fromCode/ofCode가 있으면 그걸로 바꾸면 됨
    // 예: return CancelReason.fromCode(code);
    try {
      return OrderTerminationReason.valueOf(code);
    } catch (Exception ignore) {
      return null;
    }
  }
}
