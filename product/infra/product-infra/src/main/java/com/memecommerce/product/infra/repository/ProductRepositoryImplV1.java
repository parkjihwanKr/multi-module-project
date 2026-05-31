package com.memecommerce.product.infra.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.platform.aws.ddb.codec.CursorCodec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.query.ProductPageQuery;
import com.memecommerce.product.infra.constants.ProductDdbExpressions;
import com.memecommerce.product.infra.constants.ProductDdbSchema;
import com.memecommerce.product.port.repository.ProductRepositoryV1;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.NonNull;
import software.amazon.awssdk.annotations.NotNull;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbIndex;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.BatchGetItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.BatchGetResultPage;
import software.amazon.awssdk.enhanced.dynamodb.model.BatchGetResultPageIterable;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.PageIterable;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.ReadBatch;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

public class ProductRepositoryImplV1 implements ProductRepositoryV1 {

  private static final String[] SUMMARY_PROJECTION = {
      ProductDdbSchema.FIELD_ID,
      ProductDdbSchema.FIELD_NAME,
      ProductDdbSchema.FIELD_DESCRIPTION,
      ProductDdbSchema.FIELD_PRICE,
      ProductDdbSchema.FIELD_STATUS,
      ProductDdbSchema.FIELD_CREATED_AT,
      ProductDdbSchema.FIELD_USER_SUB,
      ProductDdbSchema.FIELD_COVER_IMAGE_KEY
  };

  private final DynamoDbTable<Product> table;
  private final DynamoDbEnhancedClient enhanced;

  public ProductRepositoryImplV1(DynamoDbEnhancedClient enhanced, String tableName) {
    this.table = enhanced.table(tableName, TableSchema.fromImmutableClass(Product.class));
    this.enhanced = enhanced;
  }

  public ProductRepositoryImplV1(
      DynamoDbEnhancedClient enhanced,
      String tableName,
      software.amazon.awssdk.services.dynamodb.DynamoDbClient ignored
  ) {
    this(enhanced, tableName);
  }

  @Override
  public void createOne(@NonNull Product product) {
    // 1) 상품 id 검증
    assertKeys(product.getId());

    // 2) id 중복 방지 조건식 생성
    Expression notExists =
        Expression.builder()
            .expression(ProductDdbExpressions.conditionAttributeNotExistsId())
            .expressionNames(namesOf(ProductDdbSchema.FIELD_ID))
            .build();

    try {
      // 3) id 중복 없이 상품 저장
      table.putItem(r -> r.item(product).conditionExpression(notExists));
    } catch (ConditionalCheckFailedException e) {
      // 4) 상품 id 중복 처리
      throw new IllegalStateException("Duplicate product id", e);
    }
  }

  @Override
  public PageResult<Product> getProducts(@NonNull ProductPageQuery query) {
    // 1) 페이지 크기와 정렬 방향 계산
    int size = query.getPage().clampSize(1, 100);
    boolean asc = query.isAsc();

    // 2) 조회 인덱스와 KeyCondition 선택
    DynamoDbIndex<Product> index;
    QueryConditional keyCondition;

    switch (query.getIndex()) {
      case USER_SUB -> {
        index = table.index(ProductDdbSchema.INDEX_USER_SUB_CREATED_AT);
        keyCondition = buildUserSubCreatedAtKeyCondition(query);
      }
      case STATUS_CREATED_AT -> {
        index = table.index(ProductDdbSchema.INDEX_STATUS_CREATED_AT);
        keyCondition = buildStatusCreatedAtKeyCondition(query);
      }
      default -> throw new IllegalArgumentException("Unsupported index hint: " + query.getIndex());
    }

    // 3) 커서 복원 후 DynamoDB 페이지 조회
    Map<String, AttributeValue> lastKey = decodeCursorSafe(query.getPage().getCursor());
    List<Product> items = new ArrayList<>(size);

    while (items.size() < size) {
      QueryEnhancedRequest.Builder requestBuilder =
          QueryEnhancedRequest.builder()
              .limit(size)
              .queryConditional(keyCondition)
              .scanIndexForward(asc)
              .attributesToProject(SUMMARY_PROJECTION);

      if (lastKey != null && !lastKey.isEmpty()) {
        requestBuilder.exclusiveStartKey(lastKey);
      }

      PageIterable<Product> pages = (PageIterable<Product>) index.query(requestBuilder.build());
      Iterator<Page<Product>> iterator = pages.iterator();
      if (!iterator.hasNext()) {
        lastKey = null;
        break;
      }

      Page<Product> page = iterator.next();
      for (Product product : page.items()) {
        if (items.size() >= size) {
          break;
        }
        items.add(product);
      }

      lastKey = page.lastEvaluatedKey();
      if (lastKey == null || lastKey.isEmpty()) {
        break;
      }
    }

    // 4) 다음 커서와 페이지 결과 반환
    String next = lastKey == null || lastKey.isEmpty() ? null : CursorCodec.encode(lastKey);
    return PageResult.<Product>builder()
        .items(items)
        .nextCursor(next)
        .hasMore(next != null)
        .build();
  }

  @Override
  public Optional<Product> getOne(@NotNull String productId) {
    // 1) 상품 id 검증
    assertKeys(productId);

    // 2) PK 기반 상품 단건 조회
    return Optional.ofNullable(table.getItem(keyOf(productId)));
  }

  @Override
  public Product updateOne(@NonNull Product after) {
    // 1) 상품 id 검증
    assertKeys(after.getId());

    try {
      // 2) null 필드를 제외하고 상품 갱신
      return table.updateItem(r -> r.item(after).ignoreNulls(true));
    } catch (ConditionalCheckFailedException e) {
      // 3) 버전 불일치 등 동시성 충돌 처리
      throw new IllegalStateException("Concurrent update detected for product " + after.getId(), e);
    }
  }

  @Override
  public void deleteById(String productId) {
    // 1) 상품 id 검증
    assertKeys(productId);

    // 2) PK 기반 상품 삭제
    table.deleteItem(Key.builder().partitionValue(productId).build());
  }

  @Override
  public List<Product> findByIds(Set<String> ids) {
    if (ids == null || ids.isEmpty()) {
      return List.of();
    }

    // 1) key 검증
    ids.forEach(ProductRepositoryImplV1::assertKeys);

    // 2) BatchGetItem 요청 구성
    ReadBatch.Builder<Product> readBatchBuilder =
        ReadBatch.builder(Product.class).mappedTableResource(table);

    for (Key key : keyOfList(ids)) {
      readBatchBuilder.addGetItem(r -> r.key(key));
    }

    BatchGetItemEnhancedRequest request =
        BatchGetItemEnhancedRequest.builder()
            .addReadBatch(readBatchBuilder.build())
            .build();

    // 3) 배치 조회 실행 후 id 기준으로 결과 수집
    BatchGetResultPageIterable pages = enhanced.batchGetItem(request);
    Map<String, Product> productMap = new HashMap<>();
    for (BatchGetResultPage page : pages) {
      for (Product product : page.resultsForTable(table)) {
        productMap.put(product.getId(), product);
      }
    }

    // 4) 요청 id 순서를 유지해서 상품 목록 반환
    List<Product> result = new ArrayList<>(ids.size());
    for (String id : ids) {
      Product product = productMap.get(id);
      if (product != null) {
        result.add(product);
      }
    }

    return result;
  }

  @Override
  public void assertNameNotDuplicated(String name) {
    if (name == null || name.isBlank()) {
      throw new IllegalArgumentException("name is required");
    }

    // 1) 상품명 GSI 조회 요청 생성
    DynamoDbIndex<Product> nameIndex = table.index(ProductDdbSchema.INDEX_NAME);
    QueryConditional keyCondition =
        QueryConditional.keyEqualTo(Key.builder().partitionValue(name).build());
    QueryEnhancedRequest request =
        QueryEnhancedRequest.builder()
            .queryConditional(keyCondition)
            .limit(1)
            .attributesToProject(ProductDdbSchema.FIELD_ID)
            .build();

    // 2) 중복 상품명이 있으면 예외 처리
    PageIterable<Product> pages = (PageIterable<Product>) nameIndex.query(request);
    Iterator<Page<Product>> iterator = pages.iterator();

    if (iterator.hasNext()) {
      Page<Product> page = iterator.next();
      if (page.items() != null && !page.items().isEmpty()) {
        throw new IllegalStateException("Duplicate product name: " + name);
      }
    }
  }

  private static QueryConditional buildUserSubCreatedAtKeyCondition(ProductPageQuery query) {
    // 1) userSub 기준 생성일 범위 조건 생성
    if (query.getCreatedFrom() != null && query.getCreatedTo() != null) {
      return QueryConditional.sortBetween(
          Key.builder().partitionValue(query.getUserSub()).sortValue(query.getCreatedFrom()).build(),
          Key.builder().partitionValue(query.getUserSub()).sortValue(query.getCreatedTo()).build()
      );
    }
    if (query.getCreatedFrom() != null) {
      return QueryConditional.sortGreaterThanOrEqualTo(
          Key.builder().partitionValue(query.getUserSub()).sortValue(query.getCreatedFrom()).build()
      );
    }
    if (query.getCreatedTo() != null) {
      return QueryConditional.sortLessThanOrEqualTo(
          Key.builder().partitionValue(query.getUserSub()).sortValue(query.getCreatedTo()).build()
      );
    }
    return QueryConditional.keyEqualTo(Key.builder().partitionValue(query.getUserSub()).build());
  }

  private static QueryConditional buildStatusCreatedAtKeyCondition(ProductPageQuery query) {
    // 1) status 기준 생성일 범위 조건 생성
    if (query.getCreatedFrom() != null && query.getCreatedTo() != null) {
      return QueryConditional.sortBetween(
          Key.builder().partitionValue(query.getStatus()).sortValue(query.getCreatedFrom()).build(),
          Key.builder().partitionValue(query.getStatus()).sortValue(query.getCreatedTo()).build()
      );
    }
    if (query.getCreatedFrom() != null) {
      return QueryConditional.sortGreaterThanOrEqualTo(
          Key.builder().partitionValue(query.getStatus()).sortValue(query.getCreatedFrom()).build()
      );
    }
    if (query.getCreatedTo() != null) {
      return QueryConditional.sortLessThanOrEqualTo(
          Key.builder().partitionValue(query.getStatus()).sortValue(query.getCreatedTo()).build()
      );
    }
    return QueryConditional.keyEqualTo(Key.builder().partitionValue(query.getStatus()).build());
  }

  private static Map<String, AttributeValue> decodeCursorSafe(String cursor) {
    try {
      return CursorCodec.decode(cursor);
    } catch (Exception e) {
      throw new IllegalArgumentException("Invalid cursor", e);
    }
  }

  private static void assertKeys(String productId) {
    if (productId == null || productId.isBlank()) {
      throw new IllegalArgumentException("productId is required");
    }
  }

  private static Key keyOf(String productId) {
    return Key.builder().partitionValue(productId).build();
  }

  private static List<Key> keyOfList(Set<String> ids) {
    List<Key> result = new ArrayList<>(ids.size());
    for (String id : ids) {
      result.add(keyOf(id));
    }
    return result;
  }

  private static Map<String, String> namesOf(String... fields) {
    Set<String> targets = Set.of(fields);
    Map<String, String> names = new LinkedHashMap<>();
    for (Map.Entry<String, String> entry : ProductDdbExpressions.namesForProductFields().entrySet()) {
      if (targets.contains(entry.getValue())) {
        names.put(entry.getKey(), entry.getValue());
      }
    }
    return names;
  }
}