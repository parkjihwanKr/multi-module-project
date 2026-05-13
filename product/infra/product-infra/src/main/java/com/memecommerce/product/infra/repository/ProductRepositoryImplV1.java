package com.memecommerce.product.infra.repository;

import com.memecommerce.platform.aws.ddb.codec.CursorCodec;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.query.ProductPageQuery;
import com.memecommerce.product.infra.constants.ProductDdbConstants;
import com.memecommerce.product.port.repository.ProductRepositoryV1;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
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
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

public class ProductRepositoryImplV1 implements ProductRepositoryV1 {

  private final DynamoDbTable<Product> table;
  // low-level client 추가
  private final DynamoDbClient dynamoDb;
  private final DynamoDbEnhancedClient enhanced;

  public ProductRepositoryImplV1(
      DynamoDbEnhancedClient enhanced, String tableName, DynamoDbClient dynamoDb) {
    this.table = enhanced.table(tableName, TableSchema.fromImmutableClass(Product.class));
    this.dynamoDb = dynamoDb;
    this.enhanced = enhanced;
  }

  @Override
  public void createOne(@NonNull Product product) {
    assertKeys(product.getId());
    // 조건부 Put — id 중복 방지
    Expression notExists = Expression.builder()
        .expression(ProductDdbConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID_NAME)
        .putExpressionName(ProductDdbConstants.NAME_ID, ProductDdbConstants.FIELD_ID)
        .build();
    try {
      table.putItem(r -> r.item(product).conditionExpression(notExists));
    } catch (ConditionalCheckFailedException dup) {
      // id 충돌 → 상위로 올려 409 매핑
      throw new IllegalStateException("Duplicate product id", dup);
    }
  }

  @Override
  public PageResult<Product> getProducts(@NonNull ProductPageQuery q) {
    final int size = q.getPage().clampSize(1, 100);
    final boolean asc = q.isAsc();

    DynamoDbIndex<Product> idx;
    QueryConditional keyCond;

    switch (q.getIndex()) {
      case USER_SUB -> {
        idx = table.index(ProductDdbConstants.INDEX_USER_SUB_CREATED_AT);  // PK=userSub, SK=createdAt
        keyCond = buildUserSubCreatedAtKeyCond(q);      // 상태 필터 없음 = 모든 상태 허용
      }
      case STATUS_CREATED_AT -> {
        idx = table.index(ProductDdbConstants.INDEX_STATUS_CREATED_AT);   // PK=status, SK=createdAt
        keyCond = buildStatusCreatedAtKeyCond(q);       // status는 필수 (ON_SALE 기본)
      }
      default -> throw new IllegalArgumentException("Unsupported index hint: " + q.getIndex());
    }

    Map<String, AttributeValue> lastKey = decodeCursorSafe(q.getPage().getCursor());

    String[] projection = new String[] {
        "id", "name", "description", "price",
        "status", "createdAt", "userSub", "coverImageKey"
    };

    List<Product> items = new ArrayList<>(size);
    while (items.size() < size) {
      QueryEnhancedRequest.Builder qb = QueryEnhancedRequest.builder()
          .limit(size)
          .queryConditional(keyCond)
          .scanIndexForward(asc)
          .attributesToProject(projection);

      if (lastKey != null && !lastKey.isEmpty()) qb.exclusiveStartKey(lastKey);

      PageIterable<Product> pit = (PageIterable<Product>) idx.query(qb.build());
      Iterator<Page<Product>> it = pit.iterator();
      if (!it.hasNext()) { lastKey = null; break; }

      Page<Product> page = it.next();
      for (Product p : page.items()) {
        if (items.size() >= size) break;
        items.add(p);
      }
      lastKey = page.lastEvaluatedKey();
      if (lastKey == null || lastKey.isEmpty()) break;
    }

    String next = (lastKey == null || lastKey.isEmpty()) ? null : CursorCodec.encode(lastKey);
    return PageResult.<Product>builder()
        .items(items)
        .nextCursor(next)
        .hasMore(next != null)
        .build();
  }

  @Override
  public Optional<Product> getOne(@NotNull String productId) {
    assertKeys(productId);
    return Optional.ofNullable(table.getItem(keyOf(productId)));
  }

  @Override
  public Product updateOne(@NonNull Product after) {
    assertKeys(after.getId());
    try {
      return table.updateItem(r -> r.item(after).ignoreNulls(true));
    } catch (ConditionalCheckFailedException e) {
      // 버전 불일치 등 동시성 충돌
      throw new IllegalStateException(
          "Concurrent update detected for product " + after.getId(), e);
    }
  }

  @Override
  public void deleteById(String productId) {
    assertKeys(productId);
    table.deleteItem(
        Key.builder().partitionValue(productId).build());
  }

  @Override
  public List<Product> findByIds(Set<String> ids) {
    if (ids == null || ids.isEmpty()) return List.of();

    // 1) key 검증
    ids.forEach(ProductRepositoryImplV1::assertKeys);

    // 2) 키 리스트 생성 (지금 만들어둔 keyOfList 사용)
    List<Key> keys = keyOfList(ids);

    // 3) BatchGetItemEnhancedRequest 구성
    var readBatchBuilder = ReadBatch.builder(Product.class)
        .mappedTableResource(table);

    for (Key key : keys) readBatchBuilder.addGetItem(r -> r.key(key));

    BatchGetItemEnhancedRequest request = BatchGetItemEnhancedRequest.builder()
        .addReadBatch(readBatchBuilder.build())
        .build();

    // 4) 배치 조회 실행
    BatchGetResultPageIterable pages = enhanced.batchGetItem(request);

    // 5) 결과를 id -> Product 맵으로 모으기
    Map<String, Product> productMap = new HashMap<>();
    for (BatchGetResultPage page : pages) {
      // page.resultsForTable(table) 로 현재 테이블의 결과만 뽑음
      for (Product p : page.resultsForTable(table)) productMap.put(p.getId(), p);
    }

    // 6) 호출 순서 유지해서 List<Product> 반환
    List<Product> result = new ArrayList<>(ids.size());
    for (String id : ids) {
      Product p = productMap.get(id);
      if (p != null) result.add(p);
    }

    return result;
  }

  @Override
  public void assertNameNotDuplicated(String name) {
    if (name == null || name.isBlank()) {
      throw new IllegalArgumentException("name is required");
    }

    DynamoDbIndex<Product> nameIdx = table.index(ProductDdbConstants.INDEX_NAME);

    QueryConditional keyCond = QueryConditional.keyEqualTo(
        Key.builder().partitionValue(name).build()
    );

    QueryEnhancedRequest req = QueryEnhancedRequest.builder()
        .queryConditional(keyCond)
        .limit(1)
        .attributesToProject("id")
        .build();

    PageIterable<Product> pages = (PageIterable<Product>) nameIdx.query(req);
    Iterator<Page<Product>> it = pages.iterator();

    if (it.hasNext()) {
      Page<Product> p = it.next();
      if (p.items() != null && !p.items().isEmpty()) {
        throw new IllegalStateException("Duplicate product name: " + name);
      }
    }
  }

  private static QueryConditional buildUserSubCreatedAtKeyCond(ProductPageQuery q) {
    // PK=userSub, SK=createdAt
    if (q.getCreatedFrom() != null && q.getCreatedTo() != null) {
      return QueryConditional.sortBetween(
          Key.builder().partitionValue(q.getUserSub()).sortValue(q.getCreatedFrom()).build(),
          Key.builder().partitionValue(q.getUserSub()).sortValue(q.getCreatedTo()).build()
      );
    } else if (q.getCreatedFrom() != null) {
      return QueryConditional.sortGreaterThanOrEqualTo(
          Key.builder().partitionValue(q.getUserSub()).sortValue(q.getCreatedFrom()).build()
      );
    } else if (q.getCreatedTo() != null) {
      return QueryConditional.sortLessThanOrEqualTo(
          Key.builder().partitionValue(q.getUserSub()).sortValue(q.getCreatedTo()).build()
      );
    } else {
      return QueryConditional.keyEqualTo(
          Key.builder().partitionValue(q.getUserSub()).build()
      );
    }
  }

  private static QueryConditional buildStatusCreatedAtKeyCond(ProductPageQuery q) {
    // PK=status, SK=createdAt
    if (q.getCreatedFrom() != null && q.getCreatedTo() != null) {
      return QueryConditional.sortBetween(
          Key.builder().partitionValue(q.getStatus()).sortValue(q.getCreatedFrom()).build(),
          Key.builder().partitionValue(q.getStatus()).sortValue(q.getCreatedTo()).build()
      );
    } else if (q.getCreatedFrom() != null) {
      return QueryConditional.sortGreaterThanOrEqualTo(
          Key.builder().partitionValue(q.getStatus()).sortValue(q.getCreatedFrom()).build()
      );
    } else if (q.getCreatedTo() != null) {
      return QueryConditional.sortLessThanOrEqualTo(
          Key.builder().partitionValue(q.getStatus()).sortValue(q.getCreatedTo()).build()
      );
    } else {
      return QueryConditional.keyEqualTo(
          Key.builder().partitionValue(q.getStatus()).build()
      );
    }
  }

  private static Map<String, AttributeValue> decodeCursorSafe(String cursor) {
    try { return CursorCodec.decode(cursor); }
    catch (Exception e) { throw new IllegalArgumentException("Invalid cursor", e); }
  }


  private static void assertKeys(String productId) {
    if (productId == null || productId.isBlank())
      throw new IllegalArgumentException("productId is required");
  }

  private static Key keyOf(String productId){
    return Key.builder().partitionValue(productId).build();
  }

  // 상품이 많아질 것을 대비해, stream은 지양
  private static List<Key> keyOfList(Set<String> ids){
    List<Key> result = new ArrayList<>(ids.size());
    for (String id : ids) result.add(keyOf(id));
    return result;
  }
}
