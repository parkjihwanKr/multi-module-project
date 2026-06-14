package com.memecommerce.order.infra.repository;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderType;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.constants.OrderDdbExpressions;
import com.memecommerce.order.infra.constants.OrderDdbSchema;
import com.memecommerce.order.infra.constants.OrderDdbTokens;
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

    // 1) 議고쉶 Repository ?ㅽ뻾???꾩슂??DynamoDB Client? ?뚯씠釉붾챸 寃利?
    this.dynamoDbClient = OrderRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = OrderRepositorySupport.requireTable(tableName);

    // 2) 議고쉶 ?붿껌 寃利앷린 議댁옱 ?щ? ?뺤씤
    if (validator == null) throw new OrderCustomException(OrderExceptionCode.CONFLICT);
    this.validator = validator;
  }

  @Override
  public Optional<Order> existingOrderOpt(String productId, String orderedSub) {
    // 1) ?곹뭹 ID? 二쇰Ц???앸퀎??寃利?
    validator.validateExistingOrder(productId, orderedSub);

    // 2) 二쇰Ц??+ ?곹뭹 ID 湲곗??쇰줈 湲곗〈 二쇰Ц 議고쉶
    QueryResponse response =
        dynamoDbClient.query(
            QueryRequest.builder()
                .tableName(table)
                .indexName(OrderIndexHint.ORDERED_SUB_TARGET_ID_INDEX)
                .keyConditionExpression(OrderDdbExpressions.KEY_CONDITION_ORDERED_SUB_TARGET_ID)
                .expressionAttributeValues(
                    Map.of(
                        OrderDdbTokens.VALUE_ORDERED_SUB,
                        AttributeValue.fromS(orderedSub),
                        OrderDdbTokens.VALUE_TARGET_ID,
                        AttributeValue.fromS(productId)))
                .limit(1)
                .build());

    // 3) 湲곗〈 二쇰Ц???놁쑝硫?鍮?Optional 諛섑솚
    if (response.items() == null || response.items().isEmpty()) {
      return Optional.empty();
    }

    // 4) 議고쉶??二쇰Ц Item???꾨찓??媛앹껜濡?蹂??
    return Optional.of(OrderItemMapper.toDomain(response.items().get(0)));
  }

  @Override
  public Optional<Order> findById(String id) {
    // 1) 二쇰Ц ID 議고쉶 ?붿껌媛?寃利?
    validator.validateFindById(id);

    // 2) PK 湲곗??쇰줈 二쇰Ц Item 議고쉶
    Map<String, AttributeValue> item =
        dynamoDbClient.getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(Map.of(OrderDdbSchema.FIELD_ID, AttributeValue.fromS(id)))
                    .build())
            .item();

    // 3) 二쇰Ц???놁쑝硫?鍮?Optional 諛섑솚
    if (item == null || item.isEmpty()) {
      return Optional.empty();
    }

    // 4) 議고쉶??二쇰Ц Item???꾨찓??媛앹껜濡?蹂??
    return Optional.of(OrderItemMapper.toDomain(item));
  }

  @Override
  public Optional<Order> findByIdempotencyKey(String idempotencyKey) {
    // 1) 硫깅벑??議고쉶 ?붿껌媛?寃利?
    validator.validateFindByIdempotencyKey(idempotencyKey);

    // 2) idempotencyKey GSI 湲곗??쇰줈 二쇰Ц 議고쉶
    QueryResponse response =
        dynamoDbClient.query(
            QueryRequest.builder()
                .tableName(table)
                .indexName(OrderIndexHint.IDEMPOTENCY_KEY_INDEX)
                .keyConditionExpression(OrderDdbExpressions.KEY_CONDITION_IDEMPOTENCY_KEY)
                .expressionAttributeValues(
                    Map.of(
                        OrderDdbTokens.VALUE_IDEMPOTENCY_KEY,
                        AttributeValue.fromS(idempotencyKey)))
                .limit(1)
                .build());

    // 3) 議고쉶 寃곌낵媛 ?놁쑝硫?鍮?Optional 諛섑솚
    if (response.items() == null || response.items().isEmpty()) {
      return Optional.empty();
    }

    // 4) 議고쉶??二쇰Ц Item???꾨찓??媛앹껜濡?蹂??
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
              .indexName(OrderIndexHint.TARGET_ID_PAID_AT_INDEX)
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

    // 1) ??二쇰Ц 紐⑸줉 ?섏씠吏 議고쉶 ?붿껌媛?寃利?
    validator.validatePageRequest("orderedSub", orderedSub, pageRequest);

    // 2) 二쇰Ц??湲곗? GSI濡???二쇰Ц 紐⑸줉 議고쉶
    return findFilteredOrderPage(
        OrderIndexHint.ORDERED_SUB_CREATED_AT_INDEX,
        OrderDdbExpressions.KEY_CONDITION_ORDERED_SUB,
        OrderDdbTokens.VALUE_ORDERED_SUB,
        orderedSub,
        status,
        orderTypes,
        pageRequest,
        cursor -> exclusiveStartKeyForMyOrder(orderedSub, cursor),
        OrderQueryRepositoryImplV1::encodeMyOrderCursor);
  }

  @Override
  public PageResult<Order> findMyProductOrderPage(
      String itemOwnerSub,
      String status,
      List<OrderType> orderTypes,
      PageRequest pageRequest) {

    // 1) ???곹뭹 二쇰Ц 紐⑸줉 ?섏씠吏 議고쉶 ?붿껌媛?寃利?
    validator.validatePageRequest("itemOwnerSub", itemOwnerSub, pageRequest);

    // 2) ?곹뭹 ?먮ℓ??湲곗? GSI濡????곹뭹 二쇰Ц 紐⑸줉 議고쉶
    return findFilteredOrderPage(
        OrderIndexHint.ITEM_OWNER_SUB_INDEX,
        OrderDdbExpressions.KEY_CONDITION_ITEM_OWNER_SUB,
        OrderDdbTokens.VALUE_ITEM_OWNER_SUB,
        itemOwnerSub,
        status,
        orderTypes,
        pageRequest,
        cursor -> exclusiveStartKeyForMyProduct(itemOwnerSub, cursor),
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

    // 1) ?ъ슜?먯뿉寃??몄텧 媛?ν븳 二쇰Ц Item???꾩쟻??由ъ뒪???앹꽦
    List<Map<String, AttributeValue>> visibleItems = new ArrayList<>();

    // 2) 而ㅼ꽌 湲곕컲 議고쉶瑜??꾪븳 ?쒖옉 ??珥덇린??
    Map<String, AttributeValue> exclusiveStartKey = null;

    // 3) ?붿껌 而ㅼ꽌媛 ?덉쑝硫?DynamoDB ExclusiveStartKey濡?蹂듭썝
    if (pageRequest.getCursor() != null && !pageRequest.getCursor().isBlank()) {
      exclusiveStartKey = cursorDecoder.apply(pageRequest.getCursor());
    }

    do {
      // 4) ?뚰떚??議곌굔, ?곹깭 ?꾪꽣, ??젣 ?쒖쇅 議곌굔???ы븿??Query ?붿껌 ?앹꽦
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

      // 5) ?ㅼ쓬 ?섏씠吏媛 ?덉쑝硫?ExclusiveStartKey ?ㅼ젙
      if (exclusiveStartKey != null && !exclusiveStartKey.isEmpty()) {
        queryBuilder.exclusiveStartKey(exclusiveStartKey);
      }

      // 6) DynamoDB Query ?ㅽ뻾
      QueryResponse response = dynamoDbClient.query(queryBuilder.build());

      // 7) 議고쉶??Item??寃곌낵 ?꾨낫 紐⑸줉??異붽?
      if (response.items() != null && !response.items().isEmpty()) {
        visibleItems.addAll(response.items());
      }

      // 8) ?ㅼ쓬 議고쉶瑜??꾪븳 LastEvaluatedKey 媛깆떊
      exclusiveStartKey = response.lastEvaluatedKey();

      // 9) ?붿껌 size蹂대떎 1媛????뺣낫?섎㈃ ?ㅼ쓬 而ㅼ꽌 ?앹꽦???꾪빐 諛섎났 醫낅즺
      if (visibleItems.size() > pageRequest.getSize()) {
        break;
      }
    } while (exclusiveStartKey != null && !exclusiveStartKey.isEmpty());

    // 10) 議고쉶 寃곌낵? ?ㅼ쓬 而ㅼ꽌瑜?PageResult濡?蹂??
    return extractPageResult(visibleItems, pageRequest.getSize(), cursorEncoder);
  }

  private static PageResult<Order> extractPageResult(
      List<Map<String, AttributeValue>> visibleItems,
      int size,
      java.util.function.Function<Map<String, AttributeValue>, String> cursorEncoder) {

    // 1) ?묐떟???댁쓣 二쇰Ц ?꾨찓??紐⑸줉 ?앹꽦
    List<Order> orders = new ArrayList<>();

    // 2) 議고쉶 寃곌낵媛 ?놁쑝硫?鍮??섏씠吏 諛섑솚
    if (visibleItems == null || visibleItems.isEmpty()) {
      return PageResult.of(orders, null);
    }

    // 3) ?붿껌 size留뚰겮留??ъ슜???묐떟 紐⑸줉?쇰줈 蹂??
    int visibleSize = Math.min(visibleItems.size(), size);
    for (int i = 0; i < visibleSize; i++) {
      orders.add(OrderItemMapper.toDomain(visibleItems.get(i)));
    }

    // 4) size蹂대떎 留롮씠 議고쉶??寃쎌슦 ?ㅼ쓬 而ㅼ꽌 ?앹꽦
    String nextCursor = null;
    if (visibleItems.size() > size) {
      nextCursor = cursorEncoder.apply(visibleItems.get(size - 1));
    }

    // 5) 二쇰Ц 紐⑸줉怨??ㅼ쓬 而ㅼ꽌瑜?PageResult濡?諛섑솚
    return PageResult.of(orders, nextCursor);
  }

  private static Map<String, String> buildPageFilterNames(
      String status, List<OrderType> orderTypes) {
    // 1) ??젣 ?쒖쇅 ?꾪꽣???꾩슂???꾨뱶紐?留ㅽ븨
    Map<String, String> names = new HashMap<>();
    names.put(OrderDdbTokens.NAME_IS_DELETED, OrderDdbSchema.FIELD_IS_DELETED);

    // 2) ?곹깭 ?꾪꽣媛 ?덉쑝硫?status ?꾨뱶紐낅룄 留ㅽ븨
    if (status != null && !status.isBlank()) {
      names.put(OrderDdbTokens.NAME_STATUS, OrderDdbSchema.FIELD_STATUS);
    }
    if (hasOrderTypeFilter(orderTypes)) {
      names.put(OrderDdbTokens.NAME_ORDER_TYPE, OrderDdbSchema.FIELD_ORDER_TYPE);
    }

    return names;
  }

  private static Map<String, AttributeValue> buildPageFilterValues(
      String partitionKeyToken,
      String partitionValue,
      String status,
      List<OrderType> orderTypes) {

    // 1) Query? FilterExpression???꾩슂??媛?留ㅽ븨
    Map<String, AttributeValue> values = new HashMap<>();

    // 2) ?곹깭 ?꾪꽣媛 ?덉쑝硫??곹깭媛?異붽?
    if (status != null && !status.isBlank()) {
      values.put(OrderDdbTokens.VALUE_STATUS, AttributeValue.fromS(status));
    }
    if (hasOrderTypeFilter(orderTypes)) {
      for (int i = 0; i < orderTypes.size(); i++) {
        values.put(orderTypeValueToken(i), AttributeValue.fromS(orderTypes.get(i).getCode()));
      }
    }

    // 3) ??젣?섏? ?딆? 二쇰Ц ?꾪꽣? ?뚰떚????媛?異붽?
    values.put(OrderDdbTokens.VALUE_FALSE, AttributeValue.fromBool(false));
    values.put(partitionKeyToken, AttributeValue.fromS(partitionValue));

    return values;
  }

  private static String buildPageFilterExpression(String status, List<OrderType> orderTypes) {
    List<String> expressions = new ArrayList<>();
    expressions.add("(" + OrderDdbExpressions.CONDITION_FILTER_NOT_DELETED + ")");

    if (status != null && !status.isBlank()) {
      expressions.add(OrderDdbTokens.NAME_STATUS + " = " + OrderDdbTokens.VALUE_STATUS);
    }
    if (hasOrderTypeFilter(orderTypes)) {
      expressions.add(
          OrderDdbTokens.NAME_ORDER_TYPE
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
    return OrderDdbTokens.VALUE_ORDER_TYPE + index;
  }

  private static String buildNotDeletedStatusFilterExpression(String status) {
    // 1) ?곹깭 ?꾪꽣媛 ?덉쑝硫??곹깭 + ??젣 ?쒖쇅 議곌굔 ?ъ슜
    if (status != null && !status.isBlank()) {
      return OrderDdbExpressions.CONDITION_FILTER_STATUS_AND_NOT_DELETED;
    }

    // 2) ?곹깭 ?꾪꽣媛 ?놁쑝硫???젣 ?쒖쇅 議곌굔留??ъ슜
    return OrderDdbExpressions.CONDITION_FILTER_NOT_DELETED;
  }

  private static String encodeMyOrderCursor(Map<String, AttributeValue> attrs) {
    // 1) ??二쇰Ц 紐⑸줉 而ㅼ꽌???꾩슂???뺣젹 ?ㅼ? 二쇰Ц ID 異붿텧
    String createdAtEpochMillis = attrs.get(OrderDdbSchema.FIELD_CREATED_AT).n();
    String id = attrs.get(OrderDdbSchema.FIELD_ID).s();

    // 2) 而ㅼ꽌 ?먮Ц ?앹꽦
    String raw = createdAtEpochMillis + OrderDdbSchema.CURSOR_DELIMITER + id;

    // 3) URL-safe Base64 而ㅼ꽌濡??몄퐫??
    return Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString(raw.getBytes(StandardCharsets.UTF_8));
  }

  private static Map<String, AttributeValue> exclusiveStartKeyForMyOrder(
      String orderedSub,
      String cursor) {

    // 1) ??二쇰Ц 紐⑸줉 而ㅼ꽌瑜??뺣젹 ?ㅼ? 二쇰Ц ID濡?蹂듭썝
    String[] decoded = decodeCursor(cursor, 2);
    long createdAtEpochMillis = parseCursorLong(decoded[0]);
    String id = decoded[1];

    // 2) DynamoDB ExclusiveStartKey ?앹꽦
    return Map.of(
        OrderDdbSchema.FIELD_ID, AttributeValue.fromS(id),
        OrderDdbSchema.FIELD_ORDERED_SUB, AttributeValue.fromS(orderedSub),
        OrderDdbSchema.FIELD_CREATED_AT,
        AttributeValue.fromN(Long.toString(createdAtEpochMillis)));
  }

  private static String encodeMyProductCursor(Map<String, AttributeValue> attrs) {
    // 1) ???곹뭹 二쇰Ц 紐⑸줉 而ㅼ꽌???꾩슂??二쇰Ц ID 異붿텧
    String id = attrs.get(OrderDdbSchema.FIELD_ID).s();

    // 2) URL-safe Base64 而ㅼ꽌濡??몄퐫??
    return Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString(id.getBytes(StandardCharsets.UTF_8));
  }

  private static Map<String, AttributeValue> exclusiveStartKeyForMyProduct(
      String itemOwnerSub,
      String cursor) {

    // 1) ???곹뭹 二쇰Ц 紐⑸줉 而ㅼ꽌瑜?二쇰Ц ID濡?蹂듭썝
    String id = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);

    // 2) DynamoDB ExclusiveStartKey ?앹꽦
    return Map.of(
        OrderDdbSchema.FIELD_ID, AttributeValue.fromS(id),
        OrderDdbSchema.FIELD_ITEM_OWNER_SUB, AttributeValue.fromS(itemOwnerSub));
  }

  private static String[] decodeCursor(String cursor, int expectedSize) {
    try {
      // 1) URL-safe Base64 而ㅼ꽌瑜??먮Ц 臾몄옄?대줈 ?붿퐫??
      String decoded = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);

      // 2) 而ㅼ꽌 援щ텇?먮? 湲곗??쇰줈 ?좏겙 遺꾨━
      String[] tokens = decoded.split("\\Q" + OrderDdbSchema.CURSOR_DELIMITER + "\\E", -1);

      // 3) 湲곕????좏겙 媛쒖닔? ?ㅻⅤ硫??섎せ??而ㅼ꽌濡?泥섎━
      if (tokens.length != expectedSize) {
        throw new OrderCustomException(OrderExceptionCode.INVALID_CURSOR);
      }

      return tokens;

    } catch (IllegalArgumentException ex) {
      // 4) Base64 ?붿퐫???ㅽ뙣 ?먮뒗 ?섎せ???뺤떇? ?섎せ??而ㅼ꽌濡?泥섎━
      throw new OrderCustomException(OrderExceptionCode.INVALID_CURSOR);
    }
  }

  private static long parseCursorLong(String value) {
    try {
      // 1) 而ㅼ꽌???レ옄 臾몄옄?댁쓣 long 媛믪쑝濡?蹂??
      return Long.parseLong(value);

    } catch (NumberFormatException ex) {
      // 2) ?レ옄 蹂???ㅽ뙣???섎せ??而ㅼ꽌濡?泥섎━
      throw new OrderCustomException(OrderExceptionCode.INVALID_CURSOR);
    }
  }
}
