package com.memecommerce.product.infra.query.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.aws.ddb.codec.CursorCodec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductSummary;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.infra.ddb.constants.ProductDdbExpressions;
import com.memecommerce.product.infra.ddb.mapper.ProductItemMapper;
import com.memecommerce.product.infra.ddb.schema.ProductDdbSchema;
import com.memecommerce.product.infra.ddb.support.ProductRepositorySupport;
import com.memecommerce.product.infra.query.validator.ProductQueryValidator;
import com.memecommerce.product.port.query.usecase.query.GetProductSummaryPageQuery;
import com.memecommerce.product.port.query.usecase.result.GetProductSummaryResult;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

public class ProductQueryRepositoryImplV1 {

  private static final String VALUE_STATUS = ":status";
  private static final String VALUE_OWNER_SUB = ":ownerSub";
  private static final String VALUE_FROM = ":from";
  private static final String VALUE_TO = ":to";
  private static final String VALUE_NAME = ":summaryName";
  private static final String VALUE_NAME_PREFIX = ":summaryNamePrefix";
  private static final String VALUE_PRODUCT_SUMMARY_ID_PREFIX = ":productSummaryIdPrefix";
  private static final String VALUE_CATEGORY = ":category";
  private static final String VALUE_TAG_PREFIX = ":tag";

  private final String table;
  private final DynamoDbClient dynamoDbClient;
  private final ProductQueryValidator validator;

  public ProductQueryRepositoryImplV1(
      String table, DynamoDbClient dynamoDbClient, ProductQueryValidator validator) {
    this.table = ProductRepositorySupport.requireTable(table);
    this.dynamoDbClient = ProductRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.validator = validator;
  }

  public Optional<Product> findById(String productId) {
    // 1) 상품 id 검증
    validator.requireNonBlank("productId", productId);

    // 2) PK 기반 상품 단건 조회
    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(ProductRepositorySupport.pk(productId))
                    .consistentRead(true)
                    .build())
            .item();

    // 3) 조회 결과가 없으면 Optional.empty 반환
    if (item == null || item.isEmpty()) return Optional.empty();

    // 4) DynamoDB item을 Product 도메인으로 변환
    return Optional.of(ProductItemMapper.toDomain(item));
  }

  public void assertNameNotDuplicated(String name) {
    // 1) 상품명 검증
    validator.requireNonBlank("name", name);

    // 2) 상품명 GSI 중복 조회 요청 생성
    QueryRequest request =
        QueryRequest.builder()
            .tableName(table)
            .indexName(ProductDdbSchema.INDEX_NAME)
            .keyConditionExpression(ProductDdbExpressions.conditionNameEquals())
            .expressionAttributeNames(namesOf(ProductDdbSchema.FIELD_NAME))
            .expressionAttributeValues(
                Map.of(ProductDdbExpressions.valueName(), ProductItemMapper.stringAttr(name)))
            .projectionExpression(ProductDdbSchema.FIELD_ID)
            .limit(1)
            .build();

    // 3) 중복 상품명이 존재하면 예외 처리
    if (!dynamoDbClient.query(request).items().isEmpty()) {
      throw new ProductCustomException(ProductExceptionCode.DUPLICATE_NAME);
    }
  }

  public PageResult<GetProductSummaryResult> getSummaryPage(GetProductSummaryPageQuery query) {
    validator.requireNonNull("query", query);

    QueryRequest request = buildSummaryQueryRequest(query);
    List<GetProductSummaryResult> items = new ArrayList<>();
    Map<String, AttributeValue> lastEvaluatedKey;
    do {
      QueryResponse response = dynamoDbClient.query(request);
      for (Map<String, AttributeValue> item : response.items()) {
        items.add(GetProductSummaryResult.from(ProductItemMapper.toDomain(item)));
      }
      lastEvaluatedKey = response.lastEvaluatedKey();
      if (items.size() < query.pageSize()
          && lastEvaluatedKey != null
          && !lastEvaluatedKey.isEmpty()) {
        request = request.toBuilder().exclusiveStartKey(lastEvaluatedKey).build();
      }
    } while (items.size() < query.pageSize()
        && lastEvaluatedKey != null
        && !lastEvaluatedKey.isEmpty());

    String nextCursor = CursorCodec.encode(lastEvaluatedKey);
    return PageResult.of(items, nextCursor, nextCursor != null);
  }

  private QueryRequest buildSummaryQueryRequest(GetProductSummaryPageQuery query) {
    Map<String, String> names = new LinkedHashMap<>();
    Map<String, AttributeValue> values = new LinkedHashMap<>();

    String indexName = resolveIndexName(query);
    String keyCondition = buildKeyCondition(query, indexName, names, values);
    String filterExpression = buildFilterExpression(query, names, values);

    QueryRequest.Builder builder =
        QueryRequest.builder()
            .tableName(table)
            .indexName(indexName)
            .keyConditionExpression(keyCondition)
            .expressionAttributeNames(names)
            .expressionAttributeValues(values)
            .limit(query.pageSize())
            .scanIndexForward(query.isAsc());

    Map<String, AttributeValue> cursor = CursorCodec.decode(query.cursor());
    if (cursor != null && !cursor.isEmpty()) {
      builder.exclusiveStartKey(cursor);
    }
    if (filterExpression != null && !filterExpression.isBlank()) {
      builder.filterExpression(filterExpression);
    }
    return builder.build();
  }

  private String resolveIndexName(GetProductSummaryPageQuery query) {
    if (query.isMine()) {
      return ProductDdbSchema.INDEX_USER_SUB_CREATED_AT;
    }
    String index = query.getIndex();
    if (index == null || index.isBlank()) {
      return ProductDdbSchema.INDEX_STATUS_CREATED_AT;
    }
    return switch (index.trim().toUpperCase()) {
      case "STATUS_PRICE", "PRICE", "STATUSPRICE" -> ProductDdbSchema.INDEX_STATUS_PRICE;
      case "UPDATED_AT", "UPDATED", "UPDATEDAT" -> ProductDdbSchema.INDEX_UPDATED_AT;
      case "STATUS_CREATED_AT", "CREATED_AT", "CREATED", "STATUSCREATEDAT" ->
          ProductDdbSchema.INDEX_STATUS_CREATED_AT;
      default -> ProductDdbSchema.INDEX_STATUS_CREATED_AT;
    };
  }

  private String buildKeyCondition(
      GetProductSummaryPageQuery query,
      String indexName,
      Map<String, String> names,
      Map<String, AttributeValue> values) {
    if (ProductDdbSchema.INDEX_USER_SUB_CREATED_AT.equals(indexName)) {
      validator.requireNonBlank(ProductDdbSchema.FIELD_USER_SUB, query.getOwnerSub());
      values.put(VALUE_OWNER_SUB, ProductItemMapper.stringAttr(query.getOwnerSub()));
      return equalityWithOptionalRange(
          ProductDdbSchema.FIELD_USER_SUB,
          VALUE_OWNER_SUB,
          ProductDdbSchema.FIELD_CREATED_AT,
          query.getCreatedFrom(),
          query.getCreatedTo(),
          names,
          values);
    }

    values.put(VALUE_STATUS, ProductItemMapper.stringAttr(query.getStatus().getCode()));

    if (ProductDdbSchema.INDEX_STATUS_PRICE.equals(indexName)) {
      return equalityWithOptionalRange(
          ProductDdbSchema.FIELD_STATUS,
          VALUE_STATUS,
          ProductDdbSchema.FIELD_PRICE,
          query.getPriceFrom(),
          query.getPriceTo(),
          names,
          values);
    }

    if (ProductDdbSchema.INDEX_UPDATED_AT.equals(indexName)) {
      return equalityWithOptionalRange(
          ProductDdbSchema.FIELD_STATUS,
          VALUE_STATUS,
          ProductDdbSchema.FIELD_UPDATED_AT,
          query.getUpdatedFrom(),
          query.getUpdatedTo(),
          names,
          values);
    }

    return equalityWithOptionalRange(
        ProductDdbSchema.FIELD_STATUS,
        VALUE_STATUS,
        ProductDdbSchema.FIELD_CREATED_AT,
        query.getCreatedFrom(),
        query.getCreatedTo(),
        names,
        values);
  }

  private String equalityWithOptionalRange(
      String partitionField,
      String partitionValueToken,
      String sortField,
      Long from,
      Long to,
      Map<String, String> names,
      Map<String, AttributeValue> values) {
    String partitionName = addName(names, partitionField);
    String expression = partitionName + " = " + partitionValueToken;
    if (from == null && to == null) {
      return expression;
    }

    String sortName = addName(names, sortField);
    if (from != null && to != null) {
      values.put(VALUE_FROM, ProductItemMapper.numberAttr(from));
      values.put(VALUE_TO, ProductItemMapper.numberAttr(to));
      return expression + " AND " + sortName + " BETWEEN " + VALUE_FROM + " AND " + VALUE_TO;
    }
    if (from != null) {
      values.put(VALUE_FROM, ProductItemMapper.numberAttr(from));
      return expression + " AND " + sortName + " >= " + VALUE_FROM;
    }
    values.put(VALUE_TO, ProductItemMapper.numberAttr(to));
    return expression + " AND " + sortName + " <= " + VALUE_TO;
  }

  private String buildFilterExpression(
      GetProductSummaryPageQuery query,
      Map<String, String> names,
      Map<String, AttributeValue> values) {
    List<String> filters = new ArrayList<>();
    if (query.isMine()) {
      filters.add(addName(names, ProductDdbSchema.FIELD_STATUS) + " = " + VALUE_STATUS);
      values.put(VALUE_STATUS, ProductItemMapper.stringAttr(query.getStatus().getCode()));
      filters.add(
          "NOT begins_with("
              + addName(names, ProductDdbSchema.FIELD_ID)
              + ", "
              + VALUE_PRODUCT_SUMMARY_ID_PREFIX
              + ")");
      values.put(
          VALUE_PRODUCT_SUMMARY_ID_PREFIX, ProductItemMapper.stringAttr(ProductSummary.ID_PREFIX));
    }
    if (query.getName() != null) {
      filters.add(addName(names, ProductDdbSchema.FIELD_NAME) + " = " + VALUE_NAME);
      values.put(VALUE_NAME, ProductItemMapper.stringAttr(query.getName()));
    }
    if (query.getNamePrefix() != null) {
      filters.add(
          "begins_with("
              + addName(names, ProductDdbSchema.FIELD_NAME)
              + ", "
              + VALUE_NAME_PREFIX
              + ")");
      values.put(VALUE_NAME_PREFIX, ProductItemMapper.stringAttr(query.getNamePrefix()));
    }
    if (!query.getCategories().isEmpty()) {
      List<String> categoryFilters = new ArrayList<>();
      for (int i = 0; i < query.getCategories().size(); i++) {
        String token = VALUE_CATEGORY + i;
        categoryFilters.add(addName(names, ProductDdbSchema.FIELD_CATEGORIES) + " = " + token);
        values.put(token, ProductItemMapper.stringAttr(query.getCategories().get(i).getCode()));
      }
      filters.add("(" + String.join(" OR ", categoryFilters) + ")");
    }
    for (int i = 0; i < query.getTags().size(); i++) {
      String token = VALUE_TAG_PREFIX + i;
      filters.add("contains(" + addName(names, ProductDdbSchema.FIELD_TAGS) + ", " + token + ")");
      values.put(token, ProductItemMapper.stringAttr(query.getTags().get(i).getCode()));
    }
    return filters.isEmpty() ? null : String.join(" AND ", filters);
  }

  private static String addName(Map<String, String> names, String field) {
    String token = ProductDdbExpressions.nameOfProductField(field);
    names.put(token, field);
    return token;
  }

  private static Map<String, String> namesOf(String... fields) {
    Set<String> targets = Set.of(fields);
    Map<String, String> names = new LinkedHashMap<>();
    for (Map.Entry<String, String> entry :
        ProductDdbExpressions.namesForProductFields().entrySet()) {
      if (targets.contains(entry.getValue())) {
        names.put(entry.getKey(), entry.getValue());
      }
    }
    return names;
  }
}
