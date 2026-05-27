package com.memecommerce.cart.infra.repository;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.infra.constant.CartDdbConstants;
import com.memecommerce.cart.infra.mapper.CartItemMapper;
import com.memecommerce.cart.infra.validator.CartValidator;
import com.memecommerce.cart.port.repository.CartQueryRepositoryV1;
import com.memecommerce.cart.port.usecase.query.GetCartSummaryPageQuery;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.aws.ddb.codec.CursorCodec;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class CartQueryRepositoryImplV1 implements CartQueryRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final CartValidator validator;

  public CartQueryRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, CartValidator validator) {
    this.dynamoDbClient = CartRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = CartRepositorySupport.requireTable(table);
    this.validator = Objects.requireNonNull(validator);
  }

  @Override
  public PageResult<Cart> getSummaryPage(GetCartSummaryPageQuery query) {
    validator.validateGetSummaryPage(query);

    PageRequest pageRequest = query.getPageRequest();
    int size = pageRequest.clampSize(
        PageRequestDefaults.MIN_SIZE,
        PageRequestDefaults.MAX_SIZE);
    Map<String, AttributeValue> lastEvaluatedKey = CursorCodec.decode(pageRequest.getCursor());

    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(table)
        .indexName(Cart.USER_SUB_CREATED_AT_INDEX)
        .keyConditionExpression(CartDdbConstants.KEY_CONDITION_USER_SUB)
        .expressionAttributeNames(summaryExpressionAttributeNames())
        .expressionAttributeValues(Map.of(
            CartDdbConstants.VALUE_USER_SUB,
            AttributeValue.fromS(query.getSub())))
        .projectionExpression(CartDdbConstants.PROJECTION_SUMMARY)
        .scanIndexForward(false)
        .limit(size);

    if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
      builder.exclusiveStartKey(lastEvaluatedKey);
    }

    QueryResponse response;
    try {
      response = dynamoDbClient.query(builder.build());
    } catch (DynamoDbException ddbException) {
      throw new CartCustomException(CartExceptionCode.DDB_ERROR);
    }

    List<Cart> items = response.items().stream()
        .map(CartItemMapper::toDomain)
        .toList();
    lastEvaluatedKey = response.lastEvaluatedKey();
    String nextCursor = CursorCodec.encode(lastEvaluatedKey);

    return PageResult.of(items, nextCursor, nextCursor != null);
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
        Map.entry(CartDdbConstants.NAME_QUANTITY, CartDdbConstants.FIELD_QUANTITY),
        Map.entry(CartDdbConstants.NAME_UNIT_PRICE, CartDdbConstants.FIELD_UNIT_PRICE),
        Map.entry(CartDdbConstants.NAME_TOTAL_PRICE, CartDdbConstants.FIELD_TOTAL_PRICE),
        Map.entry(CartDdbConstants.NAME_SELECTED, CartDdbConstants.FIELD_SELECTED),
        Map.entry(CartDdbConstants.NAME_CREATED_AT, CartDdbConstants.FIELD_CREATED_AT),
        Map.entry(CartDdbConstants.NAME_UPDATED_AT, CartDdbConstants.FIELD_UPDATED_AT),
        Map.entry(CartDdbConstants.NAME_VER, CartDdbConstants.FIELD_VER));
  }
}
