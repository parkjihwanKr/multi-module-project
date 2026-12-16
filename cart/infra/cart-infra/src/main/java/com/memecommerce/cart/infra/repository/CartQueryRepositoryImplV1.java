package com.memecommerce.cart.infra.repository;

import com.memecommerce.cart.domain.entity.Cart;
import com.memecommerce.cart.domain.entity.CartStatus;
import com.memecommerce.cart.domain.entity.CartSummary;
import com.memecommerce.cart.domain.exception.CartCustomException;
import com.memecommerce.cart.domain.exception.CartExceptionCode;
import com.memecommerce.cart.infra.ddb.schema.CartDdbConstants;
import com.memecommerce.cart.infra.ddb.support.CartRepositorySupport;
import com.memecommerce.cart.infra.ddb.mapper.CartItemMapper;
import com.memecommerce.cart.infra.ddb.mapper.CartSummaryMapper;
import com.memecommerce.cart.infra.validator.CartValidator;
import com.memecommerce.cart.port.usecase.query.GetCartSummaryPageQuery;
import com.memecommerce.cart.port.usecase.query.GetCartQuery;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageRequestDefaults;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.aws.ddb.codec.CursorCodec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.BatchGetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.BatchGetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.KeysAndAttributes;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class CartQueryRepositoryImplV1 {
  private static final int BATCH_GET_THRESHOLD = 5;
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final CartValidator validator;

  public CartQueryRepositoryImplV1(
      DynamoDbClient dynamoDbClient, String table, CartValidator validator) {
    this.dynamoDbClient = CartRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = CartRepositorySupport.requireTable(table);
    this.validator = Objects.requireNonNull(validator);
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

  public int getMyCartTotalCount(String sub) {
    return findSummaryBySub(sub)
        .map(summary -> Math.max(summary.getTotalCount(), 0))
        .orElse(0);
  }

  public PageResult<Cart> getSummaryPage(GetCartSummaryPageQuery query) {
    validator.validateGetSummaryPage(query);

    PageRequest pageRequest = query.getPageRequest();
    int size = pageRequest.clampSize(
        PageRequestDefaults.MIN_SIZE,
        PageRequestDefaults.MAX_SIZE);
    Map<String, AttributeValue> lastEvaluatedKey = CursorCodec.decode(pageRequest.getCursor());

    Map<String, AttributeValue> expressionValues = new HashMap<>();
    expressionValues.put(
        CartDdbConstants.VALUE_USER_SUB,
        AttributeValue.fromS(query.getSub()));
    Map<String, String> expressionNames = new HashMap<>(summaryExpressionAttributeNames());
    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(table)
        .indexName(CartDdbConstants.USER_SUB_CREATED_AT_INDEX)
        .keyConditionExpression(CartDdbConstants.KEY_CONDITION_USER_SUB)
        .projectionExpression(CartDdbConstants.PROJECTION_SUMMARY)
        .scanIndexForward(false)
        .limit(size);

    // 합계 행도 userSub/createdAt GSI에 포함되므로 상품 행만 조회한다.
    String itemFilter = "attribute_exists(" + CartDdbConstants.NAME_ITEM_TYPE + ")";
    if (query.getStatus() != null) {
      expressionValues.put(
          CartDdbConstants.VALUE_STATUS,
          AttributeValue.fromS(query.getStatus().name()));
      expressionNames.put(CartDdbConstants.NAME_STATUS, CartDdbConstants.FIELD_STATUS);
      String statusFilter = CartDdbConstants.NAME_STATUS + " = " + CartDdbConstants.VALUE_STATUS;
      if (query.getStatus() == CartStatus.ACTIVE) {
        statusFilter = "(" + statusFilter + " OR attribute_not_exists("
            + CartDdbConstants.NAME_STATUS + "))";
      }
      itemFilter += " AND " + statusFilter;
    }
    builder.filterExpression(itemFilter);
    builder.expressionAttributeNames(expressionNames)
        .expressionAttributeValues(expressionValues);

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
        Map.entry(CartDdbConstants.NAME_VER, CartDdbConstants.FIELD_VER),
        Map.entry(CartDdbConstants.NAME_STATUS, CartDdbConstants.FIELD_STATUS));
  }
}
