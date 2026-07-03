package com.memecommerce.cart.infra.repository;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.entity.CartSummary;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.infra.ddb.schema.CartDdbConstants;
import com.memecommerce.cart.infra.ddb.support.CartRepositorySupport;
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
import software.amazon.awssdk.services.dynamodb.model.Put;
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

    try {
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  putCartItem(cart),
                  increaseSummaryCount(cart.getUserSub(), cart.getCreatedAt()))
              .build());
    } catch (TransactionCanceledException tce) {
      throw new CartCustomException(CartExceptionCode.CONFLICT);
    } catch (DynamoDbException ddbException) {
      throw new CartCustomException(CartExceptionCode.DDB_ERROR);
    }
  }

  @Override
  public void hardDeleteByIdList(List<String> idList, String sub, Instant now) {
    validator.validateIdList(idList);
    validator.validateSub(sub);
    if (now == null) {
      throw new CartCustomException(CartExceptionCode.REQUIRED_FIELD, "now");
    }

    List<TransactWriteItem> items = new ArrayList<>();
    for (String id : idList) {
      items.add(deleteCartItem(id));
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
