package com.memecommerce.cart.infra.export.repository;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.entity.CartSummary;
import com.memecommerce.cart.domain.entity.CartStatus;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.infra.ddb.mapper.CartItemMapper;
import com.memecommerce.cart.infra.ddb.mapper.CartSummaryMapper;
import com.memecommerce.cart.infra.ddb.schema.CartDdbConstants;
import com.memecommerce.cart.infra.ddb.support.CartRepositorySupport;
import com.memecommerce.cart.infra.ddb.support.CartActiveTargetKey;
import com.memecommerce.cart.infra.export.validator.CartOutboundValidator;
import com.memecommerce.cart.port.export.usecase.query.GetCartQuery;
import com.memecommerce.cart.port.export.usecase.command.ConfirmCartPaymentCommand;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.BatchGetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.BatchGetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.KeysAndAttributes;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.Delete;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class CartDdbAdapterV1 {
  private static final int BATCH_GET_THRESHOLD = 5;
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final CartOutboundValidator validator;

  public CartDdbAdapterV1(
      DynamoDbClient dynamoDbClient, String table, CartOutboundValidator validator) {
    this.dynamoDbClient = dynamoDbClient;
    this.table = table;
    this.validator = validator;
  }

  public Optional<Cart> findById(String id) {
    // 1) id 검증
    validator.validateId(id);

    // 2) DynamoDB 단건 조회 Key 생성
    Map<String, AttributeValue> key = Map.of(
        CartDdbConstants.FIELD_ID, AttributeValue.builder().s(id).build());

    GetItemResponse response;
    try {
      // 3) PK 기반으로 이모지 팩 단건 조회
      response = dynamoDbClient.getItem(
          GetItemRequest.builder()
              .tableName(table)
              .key(key)
              .build());
    } catch (DynamoDbException ddbException) {
      // 4) DynamoDB 처리 실패를 도메인 예외로 변환
      throw new CartCustomException(CartExceptionCode.DDB_ERROR);
    }

    // 5) 조회 결과가 없으면 Optional.empty 반환
    if (response.item() == null || response.item().isEmpty())
      return Optional.empty();

    // 6) 조회된 Item을 도메인 객체로 변환
    return Optional.of(CartItemMapper.toDomain(response.item()));
  }

  public int getMyCartTotalCount(String sub) {
    return findSummaryBySub(sub)
        .map(summary -> Math.max(summary.getTotalCount(), 0))
        .orElse(0);
  }

  /** 주문 라인에 저장된 장바구니 ID만 멱등적으로 결제 확정한다. */
  public void confirmPayment(ConfirmCartPaymentCommand command) {
    for (ConfirmCartPaymentCommand.Item item : command.getItems()) {
      Map<String, AttributeValue> key = Map.of(
          CartDdbConstants.FIELD_ID, AttributeValue.fromS(item.cartItemId()));
      Map<String, String> names = Map.of(
          "#id", CartDdbConstants.FIELD_ID,
          "#userSub", CartDdbConstants.FIELD_USER_SUB,
          "#itemType", CartDdbConstants.FIELD_ITEM_TYPE,
          "#itemId", CartDdbConstants.FIELD_ITEM_ID,
          "#status", CartDdbConstants.FIELD_STATUS,
          "#checkoutOrderId", CartDdbConstants.FIELD_CHECKOUT_ORDER_ID,
          "#updatedAt", CartDdbConstants.FIELD_UPDATED_AT,
          "#ver", CartDdbConstants.FIELD_VER);
      Map<String, AttributeValue> values = Map.of(
          ":sub", AttributeValue.fromS(command.getOrderedSub()),
          ":type", AttributeValue.fromS(item.targetType().replace('_', '-')),
          ":targetId", AttributeValue.fromS(item.targetId()),
          ":active", AttributeValue.fromS(CartStatus.ACTIVE.name()),
          ":confirmed", AttributeValue.fromS(CartStatus.PAYMENT_CONFIRMED.name()),
          ":orderId", AttributeValue.fromS(command.getOrderId()),
          ":now", AttributeValue.fromN(Long.toString(java.time.Instant.now().toEpochMilli())),
          ":one", AttributeValue.fromN("1"));
      try {
        UpdateItemRequest update = UpdateItemRequest.builder()
            .tableName(table).key(key)
            .updateExpression("SET #status = :confirmed, #checkoutOrderId = :orderId, #updatedAt = :now ADD #ver :one")
            .conditionExpression("attribute_exists(#id) AND #userSub = :sub AND #itemType = :type "
                + "AND #itemId = :targetId "
                + "AND (attribute_not_exists(#status) OR #status = :active) "
                + "AND (attribute_not_exists(#checkoutOrderId) OR #checkoutOrderId = :orderId)")
            .expressionAttributeNames(names)
            .expressionAttributeValues(values)
            .build();
        String markerId = CartActiveTargetKey.idOf(command.getOrderedSub(),
            com.memecommerce.cart.domain.entity.CartItemType.from(item.targetType().replace('_', '-')),
            item.targetId());
        GetItemResponse markerResponse = dynamoDbClient.getItem(GetItemRequest.builder()
            .tableName(table).key(CartRepositorySupport.pk(markerId))
            .consistentRead(true).build());
        Map<String, AttributeValue> marker = markerResponse == null || markerResponse.item() == null
            ? Map.of() : markerResponse.item();
        AttributeValue targetCartId = marker.get(CartDdbConstants.FIELD_TARGET_CART_ID);
        if (targetCartId == null || !item.cartItemId().equals(targetCartId.s())) {
          dynamoDbClient.updateItem(update);
        } else {
          dynamoDbClient.transactWriteItems(TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder().update(Update.builder()
                      .tableName(table).key(key)
                      .updateExpression(update.updateExpression())
                      .conditionExpression(update.conditionExpression())
                      .expressionAttributeNames(names).expressionAttributeValues(values)
                      .build()).build(),
                  TransactWriteItem.builder().delete(Delete.builder()
                      .tableName(table).key(CartRepositorySupport.pk(markerId))
                      .conditionExpression("targetCartId = :cartId")
                      .expressionAttributeValues(Map.of(":cartId", AttributeValue.fromS(item.cartItemId())))
                      .build()).build()).build());
        }
      } catch (ConditionalCheckFailedException | TransactionCanceledException exception) {
        Map<String, AttributeValue> current = dynamoDbClient.getItem(GetItemRequest.builder()
            .tableName(table).key(key).consistentRead(true).build()).item();
        if (!CartStatus.PAYMENT_CONFIRMED.name().equals(stringValue(current, CartDdbConstants.FIELD_STATUS))
            || !command.getOrderId().equals(stringValue(current, CartDdbConstants.FIELD_CHECKOUT_ORDER_ID))
            || !command.getOrderedSub().equals(stringValue(current, CartDdbConstants.FIELD_USER_SUB)))
          throw new CartCustomException(CartExceptionCode.CONFLICT);
      }
    }
  }

  private static String stringValue(Map<String, AttributeValue> item, String key) {
    AttributeValue value = item == null ? null : item.get(key);
    return value == null ? null : value.s();
  }

  private Optional<CartSummary> findSummaryBySub(String sub) {
    validator.validateSub(sub);

    GetItemResponse response;
    try {
      response = dynamoDbClient.getItem(
          GetItemRequest.builder()
              .tableName(table)
              .key(CartRepositorySupport.pk(CartSummary.idOf(sub)))
              .build());
    } catch (DynamoDbException ddbException) {
      throw new CartCustomException(CartExceptionCode.DDB_ERROR);
    }

    if (response.item() == null || response.item().isEmpty()) return Optional.empty();

    return Optional.of(CartSummaryMapper.toDomain(response.item()));
  }

  public List<Cart> findAll(GetCartQuery query) {
    // 1) ID 목록 검증
    validator.validateFindAll(query.getItemIdList(), query.getSub());

    // 2) 요청 개수가 적으면 단건 조회 반복
    if (query.getItemIdList().size() < BATCH_GET_THRESHOLD) {
      return query.getItemIdList().stream()
          .map(this::findById)
          .flatMap(Optional::stream)
          .toList();
    }

    // 3) 요청 개수가 많으면 BatchGetItem으로 조회
    return findAllByIdListWithBatch(query.getItemIdList());
  }

  private List<Cart> findAllByIdListWithBatch(List<String> idList) {
    // 1) BatchGetItem 요청 Key 목록 생성
    List<Map<String, AttributeValue>> keys = idList.stream()
        .map(CartRepositorySupport::pk)
        .toList();

    // 2) BatchGetItem 요청 생성
    Map<String, KeysAndAttributes> requestItems = Map.of(
        table,
        KeysAndAttributes.builder()
            .keys(keys)
            .projectionExpression(CartDdbConstants.PROJECTION_SUMMARY)
            .expressionAttributeNames(summaryExpressionAttributeNames())
            .build());

    List<Cart> carts = new ArrayList<>();

    try {
      // 3) BatchGetItem 조회
      BatchGetItemResponse response = dynamoDbClient.batchGetItem(
          BatchGetItemRequest.builder()
              .requestItems(requestItems)
              .build());

      // 4) 조회된 Item을 도메인 객체로 변환
      carts.addAll(response.responses()
          .getOrDefault(table, List.of())
          .stream()
          .map(CartItemMapper::toDomain)
          .toList());

      // 5) 처리되지 않은 Key가 있으면 재시도
      Map<String, KeysAndAttributes> unprocessedKeys = response.unprocessedKeys();

      while (unprocessedKeys != null && !unprocessedKeys.isEmpty()) {
        response = dynamoDbClient.batchGetItem(
            BatchGetItemRequest.builder()
                .requestItems(unprocessedKeys)
                .build());

        carts.addAll(response.responses()
            .getOrDefault(table, List.of())
            .stream()
            .map(CartItemMapper::toDomain)
            .toList());

        unprocessedKeys = response.unprocessedKeys();
      }

      return carts;
    } catch (DynamoDbException ddbException) {
      // 6) DynamoDB 처리 실패를 도메인 예외로 변환
      throw new CartCustomException(CartExceptionCode.DDB_ERROR);
    }
  }

  private Map<String, String> summaryExpressionAttributeNames() {
    return Map.ofEntries(
        Map.entry(CartDdbConstants.NAME_ID, CartDdbConstants.FIELD_ID),
        Map.entry(CartDdbConstants.NAME_USER_SUB, CartDdbConstants.FIELD_USER_SUB),
        Map.entry(CartDdbConstants.NAME_ITEM_TYPE, CartDdbConstants.FIELD_ITEM_TYPE),
        Map.entry(CartDdbConstants.NAME_ITEM_ID, CartDdbConstants.FIELD_ITEM_ID),
        Map.entry(CartDdbConstants.NAME_TITLE, CartDdbConstants.FIELD_TITLE),
        Map.entry(
            CartDdbConstants.NAME_THUMBNAIL_IMAGE_KEY,
            CartDdbConstants.FIELD_THUMBNAIL_IMAGE_KEY),
        Map.entry(CartDdbConstants.NAME_UNIT_PRICE, CartDdbConstants.FIELD_UNIT_PRICE),
        Map.entry(CartDdbConstants.NAME_SELECTED, CartDdbConstants.FIELD_SELECTED),
        Map.entry(CartDdbConstants.NAME_CREATED_AT, CartDdbConstants.FIELD_CREATED_AT),
        Map.entry(CartDdbConstants.NAME_UPDATED_AT, CartDdbConstants.FIELD_UPDATED_AT),
        Map.entry(CartDdbConstants.NAME_VER, CartDdbConstants.FIELD_VER));
  }
}
