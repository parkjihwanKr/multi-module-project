package com.memecommerce.order.infra.repository;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.constants.OrderDdbConstants;
import com.memecommerce.order.infra.constants.OrderIndexHint;
import com.memecommerce.order.infra.mapper.OrderItemMapper;
import com.memecommerce.order.infra.validator.OrderValidator;
import com.memecommerce.order.port.repository.OrderQueryRepositoryV1;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.time.Instant;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.Select;

public class OrderQueryRepositoryImplV1 implements OrderQueryRepositoryV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final OrderValidator validator;

  public OrderQueryRepositoryImplV1(
      DynamoDbClient dynamoDbClient,
      String tableName,
      OrderValidator validator) {

    // 1) 조회 Repository 실행에 필요한 DynamoDB Client와 테이블명 검증
    this.dynamoDbClient = OrderRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = OrderRepositorySupport.requireTable(tableName);

    // 2) 조회 요청 검증기 존재 여부 확인
    if (validator == null) throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    this.validator = validator;
  }

  @Override
  public Optional<Order> existingOrderOpt(String productId, String orderedSub) {
    // 1) 상품 ID와 주문자 식별자 검증
    validator.validateExistingOrder(productId, orderedSub);

    // 2) 주문자 + 상품 ID 기준으로 기존 주문 조회
    QueryResponse response =
        dynamoDbClient.query(
            QueryRequest.builder()
                .tableName(table)
                .indexName(OrderIndexHint.ORDERED_SUB_PRODUCT_ID_INDEX)
                .keyConditionExpression(OrderDdbConstants.KEY_CONDITION_ORDERED_SUB_PRODUCT_ID)
                .expressionAttributeValues(
                    Map.of(
                        OrderDdbConstants.VALUE_ORDERED_SUB,
                        AttributeValue.fromS(orderedSub),
                        OrderDdbConstants.VALUE_PRODUCT_ID,
                        AttributeValue.fromS(productId)))
                .limit(1)
                .build());

    // 3) 기존 주문이 없으면 빈 Optional 반환
    if (response.items() == null || response.items().isEmpty()) {
      return Optional.empty();
    }

    // 4) 조회된 주문 Item을 도메인 객체로 변환
    return Optional.of(OrderItemMapper.toDomain(response.items().get(0)));
  }

  @Override
  public Optional<Order> findById(String id) {
    // 1) 주문 ID 조회 요청값 검증
    validator.validateFindById(id);

    // 2) PK 기준으로 주문 Item 조회
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(Map.of(OrderDdbConstants.FIELD_ID, AttributeValue.fromS(id)))
                    .build())
            .item();

    // 3) 주문이 없으면 빈 Optional 반환
    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }

    // 4) 조회된 주문 Item을 도메인 객체로 변환
    return Optional.of(OrderItemMapper.toDomain(item));
  }

  @Override
  public Optional<Order> findByIdempotencyKey(String idempotencyKey) {
    // 1) 멱등키 조회 요청값 검증
    validator.validateFindByIdempotencyKey(idempotencyKey);

    // 2) idempotencyKey GSI 기준으로 주문 조회
    QueryResponse response =
        dynamoDbClient.query(
            QueryRequest.builder()
                .tableName(table)
                .indexName(OrderIndexHint.IDEMPOTENCY_KEY_INDEX)
                .keyConditionExpression(OrderDdbConstants.KEY_CONDITION_IDEMPOTENCY_KEY)
                .expressionAttributeValues(
                    Map.of(
                        OrderDdbConstants.VALUE_IDEMPOTENCY_KEY,
                        AttributeValue.fromS(idempotencyKey)))
                .limit(1)
                .build());

    // 3) 조회 결과가 없으면 빈 Optional 반환
    if (response.items() == null || response.items().isEmpty()) {
      return Optional.empty();
    }

    // 4) 조회된 주문 Item을 도메인 객체로 변환
    return Optional.of(OrderItemMapper.toDomain(response.items().get(0)));
  }

  @Override
  public long countPaidByProductIdUntil(String productId, Instant paidUntil) {
    validator.validateProductPaidUntil(productId, paidUntil);

    long count = 0L;
    Map<String, AttributeValue> exclusiveStartKey = null;
    do {
      QueryRequest.Builder request =
          QueryRequest.builder()
              .tableName(table)
              .indexName(OrderIndexHint.PRODUCT_ID_PAID_AT_INDEX)
              .keyConditionExpression("productId = :productId AND paidAt <= :paidUntil")
              .expressionAttributeValues(
                  Map.of(
                      ":productId", AttributeValue.fromS(productId),
                      ":paidUntil", AttributeValue.fromN(Long.toString(paidUntil.toEpochMilli()))))
              .select(Select.COUNT);

      if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
        request.exclusiveStartKey(exclusiveStartKey);
      }

      QueryResponse response = dynamoDbClient.query(request.build());
      count += response.count();
      exclusiveStartKey = response.lastEvaluatedKey();
    } while (exclusiveStartKey != null && !exclusiveStartKey.isEmpty());

    return count;
  }

  @Override
  public PageResult<Order> findMyOrderPage(
      String orderedSub,
      String status,
      List<OrderType> orderTypes,
      PageRequest pageRequest) {

    // 1) 내 주문 목록 페이지 조회 요청값 검증
    validator.validatePageRequest("orderedSub", orderedSub, pageRequest);

    // 2) 주문자 기준 GSI로 내 주문 목록 조회
    return findFilteredOrderPage(
        OrderIndexHint.ORDERED_SUB_CREATED_AT_INDEX,
        OrderDdbConstants.KEY_CONDITION_ORDERED_SUB,
        OrderDdbConstants.VALUE_ORDERED_SUB,
        orderedSub,
        status,
        orderTypes,
        pageRequest,
        cursor -> exclusiveStartKeyForMyOrder(orderedSub, cursor),
        OrderQueryRepositoryImplV1::encodeMyOrderCursor);
  }

  @Override
  public PageResult<Order> findMyProductOrderPage(
      String productOwnerSub,
      String status,
      List<OrderType> orderTypes,
      PageRequest pageRequest) {

    // 1) 내 상품 주문 목록 페이지 조회 요청값 검증
    validator.validatePageRequest("productOwnerSub", productOwnerSub, pageRequest);

    // 2) 상품 판매자 기준 GSI로 내 상품 주문 목록 조회
    return findFilteredOrderPage(
        OrderIndexHint.PRODUCT_OWNER_SUB_INDEX,
        OrderDdbConstants.KEY_CONDITION_PRODUCT_OWNER_SUB,
        OrderDdbConstants.VALUE_PRODUCT_OWNER_SUB,
        productOwnerSub,
        status,
        orderTypes,
        pageRequest,
        cursor -> exclusiveStartKeyForMyProduct(productOwnerSub, cursor),
        OrderQueryRepositoryImplV1::encodeMyProductCursor);
  }

  private PageResult<Order> findFilteredOrderPage(
      String indexName,
      String keyConditionExpression,
      String partitionKeyToken,
      String partitionValue,
      String status,
      List<OrderType> orderTypes,
      PageRequest pageRequest,
      java.util.function.Function<String, Map<String, AttributeValue>> cursorDecoder,
      java.util.function.Function<Map<String, AttributeValue>, String> cursorEncoder) {

    // 1) 사용자에게 노출 가능한 주문 Item을 누적할 리스트 생성
    List<Map<String, AttributeValue>> visibleItems = new ArrayList<>();

    // 2) 커서 기반 조회를 위한 시작 키 초기화
    Map<String, AttributeValue> exclusiveStartKey = null;

    // 3) 요청 커서가 있으면 DynamoDB ExclusiveStartKey로 복원
    if (pageRequest.getCursor() != null && !pageRequest.getCursor().isBlank()) {
      exclusiveStartKey = cursorDecoder.apply(pageRequest.getCursor());
    }

    do {
      // 4) 파티션 조건, 상태 필터, 삭제 제외 조건을 포함한 Query 요청 생성
      QueryRequest.Builder queryBuilder =
          QueryRequest.builder()
              .tableName(table)
              .indexName(indexName)
              .keyConditionExpression(keyConditionExpression)
              .expressionAttributeValues(
                  buildPageFilterValues(partitionKeyToken, partitionValue, status, orderTypes))
              .expressionAttributeNames(buildPageFilterNames(status, orderTypes))
              .filterExpression(buildPageFilterExpression(status, orderTypes))
              .scanIndexForward(false)
              .limit(pageRequest.getSize() + 1);

      // 5) 다음 페이지가 있으면 ExclusiveStartKey 설정
      if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
        queryBuilder.exclusiveStartKey(exclusiveStartKey);
      }

      // 6) DynamoDB Query 실행
      QueryResponse response = dynamoDbClient.query(queryBuilder.build());

      // 7) 조회된 Item을 결과 후보 목록에 추가
      if (response.items() != null && !response.items().isEmpty()) {
        visibleItems.addAll(response.items());
      }

      // 8) 다음 조회를 위한 LastEvaluatedKey 갱신
      exclusiveStartKey = response.lastEvaluatedKey();

      // 9) 요청 size보다 1개 더 확보되면 다음 커서 생성을 위해 반복 종료
      if (visibleItems.size() > pageRequest.getSize()) {
        break;
      }
    } while (exclusiveStartKey != null && !exclusiveStartKey.isEmpty());

    // 10) 조회 결과와 다음 커서를 PageResult로 변환
    return extractPageResult(visibleItems, pageRequest.getSize(), cursorEncoder);
  }

  private static PageResult<Order> extractPageResult(
      List<Map<String, AttributeValue>> visibleItems,
      int size,
      java.util.function.Function<Map<String, AttributeValue>, String> cursorEncoder) {

    // 1) 응답에 담을 주문 도메인 목록 생성
    List<Order> orders = new ArrayList<>();

    // 2) 조회 결과가 없으면 빈 페이지 반환
    if (visibleItems == null || visibleItems.isEmpty()) {
      return PageResult.of(orders, null);
    }

    // 3) 요청 size만큼만 사용자 응답 목록으로 변환
    int visibleSize = Math.min(visibleItems.size(), size);
    for (int i = 0; i < visibleSize; i++) {
      orders.add(OrderItemMapper.toDomain(visibleItems.get(i)));
    }

    // 4) size보다 많이 조회된 경우 다음 커서 생성
    String nextCursor = null;
    if (visibleItems.size() > size) {
      nextCursor = cursorEncoder.apply(visibleItems.get(size - 1));
    }

    // 5) 주문 목록과 다음 커서를 PageResult로 반환
    return PageResult.of(orders, nextCursor);
  }

  private static Map<String, String> buildPageFilterNames(
      String status, List<OrderType> orderTypes) {
    // 1) 삭제 제외 필터에 필요한 필드명 매핑
    Map<String, String> names = new HashMap<>();
    names.put(OrderDdbConstants.NAME_IS_DELETED, OrderDdbConstants.FIELD_IS_DELETED);

    // 2) 상태 필터가 있으면 status 필드명도 매핑
    if (status != null && !status.isBlank()) {
      names.put(OrderDdbConstants.NAME_STATUS, OrderDdbConstants.FIELD_STATUS);
    }
    if (hasOrderTypeFilter(orderTypes)) {
      names.put(OrderDdbConstants.NAME_ORDER_TYPE, OrderDdbConstants.FIELD_ORDER_TYPE);
    }

    return names;
  }

  private static Map<String, AttributeValue> buildPageFilterValues(
      String partitionKeyToken,
      String partitionValue,
      String status,
      List<OrderType> orderTypes) {

    // 1) Query와 FilterExpression에 필요한 값 매핑
    Map<String, AttributeValue> values = new HashMap<>();

    // 2) 상태 필터가 있으면 상태값 추가
    if (status != null && !status.isBlank()) {
      values.put(OrderDdbConstants.VALUE_STATUS, AttributeValue.fromS(status));
    }
    if (hasOrderTypeFilter(orderTypes)) {
      for (int i = 0; i < orderTypes.size(); i++) {
        values.put(orderTypeValueToken(i), AttributeValue.fromS(orderTypes.get(i).getCode()));
      }
    }

    // 3) 삭제되지 않은 주문 필터와 파티션 키 값 추가
    values.put(OrderDdbConstants.VALUE_FALSE, AttributeValue.fromBool(false));
    values.put(partitionKeyToken, AttributeValue.fromS(partitionValue));

    return values;
  }

  private static String buildPageFilterExpression(String status, List<OrderType> orderTypes) {
    List<String> expressions = new ArrayList<>();
    expressions.add("(" + OrderDdbConstants.CONDITION_FILTER_NOT_DELETED + ")");

    if (status != null && !status.isBlank()) {
      expressions.add(OrderDdbConstants.NAME_STATUS + " = " + OrderDdbConstants.VALUE_STATUS);
    }
    if (hasOrderTypeFilter(orderTypes)) {
      expressions.add(
          OrderDdbConstants.NAME_ORDER_TYPE
              + " IN ("
              + orderTypeValueTokens(orderTypes)
              + ")");
    }

    return String.join(" AND ", expressions);
  }

  private static boolean hasOrderTypeFilter(List<OrderType> orderTypes) {
    return orderTypes != null && !orderTypes.isEmpty();
  }

  private static String orderTypeValueTokens(List<OrderType> orderTypes) {
    List<String> tokens = new ArrayList<>();
    for (int i = 0; i < orderTypes.size(); i++) {
      tokens.add(orderTypeValueToken(i));
    }
    return String.join(", ", tokens);
  }

  private static String orderTypeValueToken(int index) {
    return OrderDdbConstants.VALUE_ORDER_TYPE + index;
  }

  private static String buildNotDeletedStatusFilterExpression(String status) {
    // 1) 상태 필터가 있으면 상태 + 삭제 제외 조건 사용
    if (status != null && !status.isBlank()) {
      return OrderDdbConstants.CONDITION_FILTER_STATUS_AND_NOT_DELETED;
    }

    // 2) 상태 필터가 없으면 삭제 제외 조건만 사용
    return OrderDdbConstants.CONDITION_FILTER_NOT_DELETED;
  }

  private static String encodeMyOrderCursor(Map<String, AttributeValue> attrs) {
    // 1) 내 주문 목록 커서에 필요한 정렬 키와 주문 ID 추출
    String createdAtEpochMillis = attrs.get(OrderDdbConstants.FIELD_CREATED_AT).n();
    String id = attrs.get(OrderDdbConstants.FIELD_ID).s();

    // 2) 커서 원문 생성
    String raw = createdAtEpochMillis + OrderDdbConstants.CURSOR_DELIMITER + id;

    // 3) URL-safe Base64 커서로 인코딩
    return Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString(raw.getBytes(StandardCharsets.UTF_8));
  }

  private static Map<String, AttributeValue> exclusiveStartKeyForMyOrder(
      String orderedSub,
      String cursor) {

    // 1) 내 주문 목록 커서를 정렬 키와 주문 ID로 복원
    String[] decoded = decodeCursor(cursor, 2);
    long createdAtEpochMillis = parseCursorLong(decoded[0]);
    String id = decoded[1];

    // 2) DynamoDB ExclusiveStartKey 생성
    return Map.of(
        OrderDdbConstants.FIELD_ID, AttributeValue.fromS(id),
        OrderDdbConstants.FIELD_ORDERED_SUB, AttributeValue.fromS(orderedSub),
        OrderDdbConstants.FIELD_CREATED_AT,
        AttributeValue.fromN(Long.toString(createdAtEpochMillis)));
  }

  private static String encodeMyProductCursor(Map<String, AttributeValue> attrs) {
    // 1) 내 상품 주문 목록 커서에 필요한 주문 ID 추출
    String id = attrs.get(OrderDdbConstants.FIELD_ID).s();

    // 2) URL-safe Base64 커서로 인코딩
    return Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString(id.getBytes(StandardCharsets.UTF_8));
  }

  private static Map<String, AttributeValue> exclusiveStartKeyForMyProduct(
      String productOwnerSub,
      String cursor) {

    // 1) 내 상품 주문 목록 커서를 주문 ID로 복원
    String id = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);

    // 2) DynamoDB ExclusiveStartKey 생성
    return Map.of(
        OrderDdbConstants.FIELD_ID, AttributeValue.fromS(id),
        OrderDdbConstants.FIELD_PRODUCT_OWNER_SUB, AttributeValue.fromS(productOwnerSub));
  }

  private static String[] decodeCursor(String cursor, int expectedSize) {
    try {
      // 1) URL-safe Base64 커서를 원문 문자열로 디코딩
      String decoded = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);

      // 2) 커서 구분자를 기준으로 토큰 분리
      String[] tokens = decoded.split("\\Q" + OrderDdbConstants.CURSOR_DELIMITER + "\\E", -1);

      // 3) 기대한 토큰 개수와 다르면 잘못된 커서로 처리
      if (tokens.length != expectedSize) {
        throw new OrderCustomException(OrderExceptionCode.INVALID_CURSOR);
      }

      return tokens;

    } catch (IllegalArgumentException ex) {
      // 4) Base64 디코딩 실패 또는 잘못된 형식은 잘못된 커서로 처리
      throw new OrderCustomException(OrderExceptionCode.INVALID_CURSOR);
    }
  }

  private static long parseCursorLong(String value) {
    try {
      // 1) 커서의 숫자 문자열을 long 값으로 변환
      return Long.parseLong(value);

    } catch (NumberFormatException ex) {
      // 2) 숫자 변환 실패는 잘못된 커서로 처리
      throw new OrderCustomException(OrderExceptionCode.INVALID_CURSOR);
    }
  }
}
