package com.memecommerce.cart.infra.repository;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.entity.CartSummary;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.infra.ddb.schema.CartDdbConstants;
import com.memecommerce.cart.infra.ddb.support.CartRepositorySupport;
import com.memecommerce.cart.infra.ddb.support.CartActiveTargetKey;
import com.memecommerce.cart.infra.ddb.mapper.CartItemMapper;
import com.memecommerce.cart.infra.validator.CartValidator;
import com.memecommerce.cart.port.repository.CartTxnRepositoryV1;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Delete;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.Put;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;

public class CartTxnRepositoryImplV1 implements CartTxnRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final CartValidator validator;

  public CartTxnRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, CartValidator validator) {
    this.dynamoDbClient = CartRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = CartRepositorySupport.requireTable(table);
    this.validator = Objects.requireNonNull(validator);
  }

  @Override
  public void create(Cart cart) {
    validator.validateCreate(cart);
    requireNoLegacyActiveItem(cart);

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  putCartItem(cart),
                  putActiveTarget(cart),
                  increaseSummaryCount(cart.getUserSub(), cart.getCreatedAt()))
              .build());
    } catch (TransactionCanceledException tce) {
      boolean duplicate = tce.cancellationReasons() != null
          && tce.cancellationReasons().size() > 1
          && "ConditionalCheckFailed".equals(tce.cancellationReasons().get(1).code());
      throw new CartCustomException(duplicate
          ? CartExceptionCode.ALREADY_IN_CART : CartExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      throw new CartCustomException(CartExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public void hardDeleteByIdList(List<Cart> carts, String sub, Instant now) {
    List<String> idList = carts.stream().map(Cart::getId).toList();
    validator.validateIdList(idList);
    validator.validateSub(sub);
    if (now == null) {
      throw new CartCustomException(CartExceptionCode.REQUIRED_FIELD, "now");
    }

    List<TransactWriteItem> items = new ArrayList<>();
    for (Cart cart : carts) {
      items.add(deleteCartItem(cart.getId()));
      if (ownsActiveMarker(cart)) items.add(deleteActiveTarget(cart));
    }
    items.add(decreaseSummaryCount(sub, idList.size(), now));

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(items)
              .build());
    } catch (TransactionCanceledException tce) {
      throw new CartCustomException(CartExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      throw new CartCustomException(CartExceptionCode.DDB_ERROR);
    }
  }

  private TransactWriteItem putCartItem(Cart cart) {
    return TransactWriteItem.builder()
        .put(Put.builder()
            .tableName(table)
            .item(CartItemMapper.toItem(cart))
            .conditionExpression(CartDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
            .build())
        .build();
  }

  private TransactWriteItem putActiveTarget(Cart cart) {
    return TransactWriteItem.builder().put(Put.builder()
        .tableName(table)
        .item(Map.of(
            CartDdbConstants.FIELD_ID, AttributeValue.fromS(CartActiveTargetKey.idOf(cart)),
            CartDdbConstants.FIELD_TARGET_CART_ID, AttributeValue.fromS(cart.getId())))
        .conditionExpression(CartDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
        .build()).build();
  }

  private boolean ownsActiveMarker(Cart cart) {
    try {
      Map<String, AttributeValue> marker = dynamoDbClient.getItem(GetItemRequest.builder()
          .tableName(table).key(CartRepositorySupport.pk(CartActiveTargetKey.idOf(cart)))
          .consistentRead(true).build()).item();
      AttributeValue cartId = marker.get(CartDdbConstants.FIELD_TARGET_CART_ID);
      return cartId != null && cart.getId().equals(cartId.s());
    } catch (DynamoDbException exception) {
      throw new CartCustomException(CartExceptionCode.DDB_ERROR);
    }
  }

  private TransactWriteItem deleteActiveTarget(Cart cart) {
    return TransactWriteItem.builder().delete(Delete.builder()
        .tableName(table).key(CartRepositorySupport.pk(CartActiveTargetKey.idOf(cart)))
        .conditionExpression("targetCartId = :cartId")
        .expressionAttributeValues(Map.of(":cartId", AttributeValue.fromS(cart.getId())))
        .build()).build();
  }

  private void requireNoLegacyActiveItem(Cart cart) {
    Map<String, AttributeValue> startKey = null;
    try {
      do {
        QueryRequest.Builder query = QueryRequest.builder().tableName(table)
            .indexName(CartDdbConstants.USER_SUB_TARGET_KEY_INDEX)
            .keyConditionExpression("#sub = :sub AND #target = :target")
            .expressionAttributeNames(Map.of("#sub", CartDdbConstants.FIELD_USER_SUB,
                "#target", CartDdbConstants.FIELD_USER_TARGET_KEY))
            .expressionAttributeValues(Map.of(
                ":sub", AttributeValue.fromS(cart.getUserSub()),
                ":target", AttributeValue.fromS(CartActiveTargetKey.targetOf(cart))));
        if (startKey != null && !startKey.isEmpty()) query.exclusiveStartKey(startKey);
        var response = dynamoDbClient.query(query.build());
        for (Map<String, AttributeValue> item : response.items()) {
          AttributeValue status = item.get(CartDdbConstants.FIELD_STATUS);
          if (status == null || "ACTIVE".equals(status.s()))
            throw new CartCustomException(CartExceptionCode.ALREADY_IN_CART);
        }
        startKey = response.lastEvaluatedKey();
      } while (startKey != null && !startKey.isEmpty());
    } catch (DynamoDbException exception) {
      throw new CartCustomException(CartExceptionCode.DDB_ERROR);
    }
  }

  private TransactWriteItem deleteCartItem(String id) {
    return TransactWriteItem.builder()
        .delete(Delete.builder()
            .tableName(table)
            .key(CartRepositorySupport.pk(id))
            .conditionExpression(CartDdbConstants.CONDITION_EXISTS_ID)
            .expressionAttributeNames(Map.of(
                CartDdbConstants.NAME_ID, CartDdbConstants.FIELD_ID))
            .build())
        .build();
  }

  private TransactWriteItem increaseSummaryCount(String sub, Instant now) {
    return TransactWriteItem.builder()
        .update(summaryCountUpdate(sub, 1, now)
            .expressionAttributeValues(Map.of(
                CartDdbConstants.VALUE_USER_SUB, AttributeValue.fromS(sub),
                CartDdbConstants.VALUE_TOTAL_COUNT_DELTA, AttributeValue.fromN("1"),
                CartDdbConstants.VALUE_CREATED_AT,
                AttributeValue.fromN(Long.toString(now.toEpochMilli())),
                CartDdbConstants.VALUE_UPDATED_AT,
                AttributeValue.fromN(Long.toString(now.toEpochMilli()))))
            .build())
        .build();
  }

  private TransactWriteItem decreaseSummaryCount(String sub, int deleteCount, Instant now) {
    return TransactWriteItem.builder()
        .update(summaryCountUpdate(sub, -deleteCount, now)
            .conditionExpression(CartDdbConstants.CONDITION_SUMMARY_COUNT_CAN_DECREASE)
            .expressionAttributeValues(Map.of(
                CartDdbConstants.VALUE_USER_SUB, AttributeValue.fromS(sub),
                CartDdbConstants.VALUE_TOTAL_COUNT_DELTA,
                AttributeValue.fromN(Integer.toString(-deleteCount)),
                CartDdbConstants.VALUE_DELETE_COUNT,
                AttributeValue.fromN(Integer.toString(deleteCount)),
                CartDdbConstants.VALUE_CREATED_AT,
                AttributeValue.fromN(Long.toString(now.toEpochMilli())),
                CartDdbConstants.VALUE_UPDATED_AT,
                AttributeValue.fromN(Long.toString(now.toEpochMilli()))))
            .build())
        .build();
  }

  private Update.Builder summaryCountUpdate(String sub, int delta, Instant now) {
    return Update.builder()
        .tableName(table)
        .key(summaryPk(sub))
        .updateExpression(
            "SET "
                + CartDdbConstants.NAME_USER_SUB + " = if_not_exists("
                + CartDdbConstants.NAME_USER_SUB + ", " + CartDdbConstants.VALUE_USER_SUB + "), "
                + CartDdbConstants.NAME_CREATED_AT + " = if_not_exists("
                + CartDdbConstants.NAME_CREATED_AT + ", " + CartDdbConstants.VALUE_CREATED_AT + "), "
                + CartDdbConstants.NAME_UPDATED_AT + " = " + CartDdbConstants.VALUE_UPDATED_AT
                + " ADD "
                + CartDdbConstants.NAME_TOTAL_COUNT + " "
                + CartDdbConstants.VALUE_TOTAL_COUNT_DELTA)
        .expressionAttributeNames(Map.of(
            CartDdbConstants.NAME_USER_SUB, CartDdbConstants.FIELD_USER_SUB,
            CartDdbConstants.NAME_CREATED_AT, CartDdbConstants.FIELD_CREATED_AT,
            CartDdbConstants.NAME_UPDATED_AT, CartDdbConstants.FIELD_UPDATED_AT,
            CartDdbConstants.NAME_TOTAL_COUNT, CartDdbConstants.FIELD_TOTAL_COUNT));
  }

  private Map<String, AttributeValue> summaryPk(String sub) {
    return CartRepositorySupport.pk(CartSummary.idOf(sub));
  }
}
