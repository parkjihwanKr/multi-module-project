package com.memecommerce.product.infra.repository;

import com.memecommerce.common.infra.CursorCodec;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.query.ProductIndexHint;
import com.memecommerce.product.domain.query.ProductPageQuery;
import com.memecommerce.product.domain.repository.ProductRepositoryV1;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import lombok.NonNull;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbIndex;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.PageIterable;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

public class ProductRepositoryImplV1 implements ProductRepositoryV1 {

  private final DynamoDbTable<Product> table;

  public ProductRepositoryImplV1(DynamoDbEnhancedClient enhanced, String tableName) {
    this.table = enhanced.table(tableName, TableSchema.fromImmutableClass(Product.class));
  }

  @Override
  public void createOne(@NonNull Product product) {
    assertKeys(product.getId());
    // 조건부 Put — id 중복 방지
    Expression notExists = Expression.builder()
        .expression("attribute_not_exists(#id)")
        .putExpressionName("#id", "id")
        .build();
    try {
      table.putItem(r -> r.item(product).conditionExpression(notExists));
    } catch (ConditionalCheckFailedException dup) {
      // id 충돌 → 상위로 올려 409 매핑
      throw new IllegalStateException("Duplicate product id", dup);
    }
  }

  @Override
  public PageResult<Product> getMyProducts(
      @NonNull ProductPageQuery q) {
    int size = q.getPage().clampSize(1, 100);
    boolean asc = q.getAsc() != null ? q.getAsc() : false; // 기본 최신순(내림차순=false)

    if (q.getUserSub() == null || q.getUserSub().isBlank()) {
      throw new IllegalArgumentException("userSub is required for 'my products' query");
    }

    // 1) 인덱스 분기 (현재 STATUS_CREATED_AT만 구현, 추후 확장)
    DynamoDbIndex<Product> idx;
    QueryConditional keyCond;
    switch (q.getIndex() != null ? q.getIndex() : ProductIndexHint.STATUS_CREATED_AT) {
      case STATUS_CREATED_AT -> {
        idx = table.index("StatusCreatedAtIndex");
        if (q.getStatus() == null || q.getStatus().isBlank()) {
          throw new IllegalArgumentException("status is required for StatusCreatedAtIndex");
        }
        keyCond = buildStatusCreatedAtKeyCond(q);
      }
      // case STATUS_PRICE -> { idx = table.index("StatusPriceIndex"); keyCond = ... }
      // case STATUS_UPDATED_AT -> { idx = table.index("UpdatedAtIndex"); keyCond = ... }
      default -> {
        // 안전망: 현재 정책 외 힌트가 들어오면 명확한 에러
        throw new IllegalArgumentException("Unsupported index hint: " + q.getIndex());
      }
    }

    // 2) 커서 디코드 (안전)
    Map<String, AttributeValue> eks = Map.of();
    try {
      eks = CursorCodec.decode(q.getPage().getCursor());
    } catch (Exception badCursor) {
      throw new IllegalArgumentException("Invalid cursor", badCursor);
    }

    // 3) (선택) Projection — 목록에 필요한 필드만
    String[] projection = new String[] {
        "id", "name", "price", "status", "createdAt", "userSub", "thumbnailUrl"
    };

    // 4) FilterExpression (userSub)
    Expression filter = Expression.builder()
        .expression("#userSub = :v")
        .putExpressionName("#userSub", "userSub")
        .putExpressionValue(":v", AttributeValue.builder().s(q.getUserSub()).build())
        .build();

    // 5) 필터 기반 페이징: 요청 수만큼 채울 때까지 루프
    List<Product> items = new ArrayList<>(size);
    Map<String, AttributeValue> lastKey = eks;

    while (items.size() < size) {
      QueryEnhancedRequest.Builder qb = QueryEnhancedRequest.builder()
          .limit(size) // 필터로 줄어들 수 있어 2~3배로 읽는 전략도 가능
          .queryConditional(keyCond)
          .scanIndexForward(asc)
          .attributesToProject(projection)
          .filterExpression(filter);

      if (lastKey != null && !lastKey.isEmpty()) qb.exclusiveStartKey(lastKey);

      PageIterable<Product> pit
          = (PageIterable<Product>) idx.query(qb.build());
      Iterator<Page<Product>> it = pit.iterator();
      if (!it.hasNext()) {
        lastKey = null; // 더 없음
        break;
      }

      Page<Product> page = it.next();
      for (Product p : page.items()) {
        if (items.size() >= size) break;
        items.add(p);
      }

      lastKey = page.lastEvaluatedKey();
      if (lastKey == null || lastKey.isEmpty()) break; // no more
    }

    String next = (lastKey == null || lastKey.isEmpty()) ? null : CursorCodec.encode(lastKey);
    return PageResult.<Product>builder()
        .items(items)
        .nextCursor(next)
        .hasMore(next != null)
        .build();
  }

  // ────────────────────────── 내부 헬퍼들 ──────────────────────────

  private static QueryConditional buildStatusCreatedAtKeyCond(ProductPageQuery q) {
    // PK=status, SK=createdAt (N)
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

  private static void assertKeys(String productId) {
    if (productId == null || productId.isBlank())
      throw new IllegalArgumentException("productId is required");
  }
}
