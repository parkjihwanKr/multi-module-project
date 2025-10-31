package com.memecommerce.product.infra.repository;

import com.memecommerce.common.infra.CursorCodec;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.query.ProductPageQuery;
import com.memecommerce.product.domain.repository.ProductRepositoryV1;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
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

public class ProductRepositoryImplV1 implements ProductRepositoryV1 {

  private final DynamoDbTable<Product> table;

  public ProductRepositoryImplV1(DynamoDbEnhancedClient enhanced, String tableName) {
    this.table = enhanced.table(tableName, TableSchema.fromImmutableClass(Product.class));
  }

  @Override
  public void createOne(Product product) {
    assertKeys(product.getId());
    table.putItem(product);
  }

  @Override
  public PageResult<Product> getMyProducts(ProductPageQuery q) {
    int size = q.getPage().clampSize(1, 100);
    boolean asc = q.getAsc() != null ? q.getAsc() : false; // 기본 최신순(내림차순)

    // 1) 인덱스 핸들
    DynamoDbIndex<Product> idx = table.index("StatusCreatedAtIndex");

    // 2) Key 조건 구성 (PK=status, SK 범위: createdAt)
    if (q.getStatus() == null || q.getStatus().isBlank()) {
      throw new IllegalArgumentException(
          "status is required for StatusCreatedAtIndex");
    }
    QueryConditional keyCond;
    if (q.getCreatedFrom() != null && q.getCreatedTo() != null) {
      keyCond = QueryConditional.sortBetween(
          Key.builder().partitionValue(
              q.getStatus()).sortValue(q.getCreatedFrom()).build(),
          Key.builder().partitionValue(
              q.getStatus()).sortValue(q.getCreatedTo()).build()
      );
    } else if (q.getCreatedFrom() != null) {
      keyCond = QueryConditional.sortGreaterThanOrEqualTo(
          Key.builder().partitionValue(q.getStatus()).sortValue(q.getCreatedFrom()).build()
      );
    } else if (q.getCreatedTo() != null) {
      keyCond = QueryConditional.sortLessThanOrEqualTo(
          Key.builder().partitionValue(q.getStatus()).sortValue(q.getCreatedTo()).build()
      );
    } else {
      keyCond = QueryConditional.keyEqualTo(
          Key.builder().partitionValue(q.getStatus()).build()
      );
    }

    // 3) 커서 디코드
    Map<String, AttributeValue> eks = CursorCodec.decode(q.getPage().getCursor());

    // 4) (선택) userSub 후단 필터 — 인덱스 키가 아니므로 FilterExpression 필요
    QueryEnhancedRequest.Builder qb = QueryEnhancedRequest.builder()
        .limit(size)
        .queryConditional(keyCond)
        .scanIndexForward(asc);
    if (!eks.isEmpty()) qb.exclusiveStartKey(eks);

    if (q.getUserSub() != null && !q.getUserSub().isBlank()) {
      Expression filter = Expression.builder()
          .expression("#userSub = :v")
          .putExpressionName("#userSub", "userSub")
          .putExpressionValue(
              ":v", AttributeValue.builder().s(q.getUserSub()).build())
          .build();
      qb.filterExpression(filter);
    } else {
      throw new IllegalArgumentException(
          "userSub is required for 'my products' query");
    }

    // 5) 실행 & 1페이지 수집
    PageIterable<Product> pit
        = (PageIterable<Product>) idx.query(qb.build());
    Iterator<Page<Product>> it = pit.iterator();
    if (!it.hasNext()) {
      return PageResult.<Product>builder()
          .items(List.of()).nextCursor(null).hasMore(false).build();
    }
    Page<Product> first = it.next();
    List<Product> items = new ArrayList<>();
    first.items().forEach(items::add);

    // 6) 커서 인코드
    String next = CursorCodec.encode(first.lastEvaluatedKey());
    return PageResult.<Product>builder()
        .items(items).nextCursor(next).hasMore(next != null).build();
  }

  private static void assertKeys(String productId) {
    if (productId == null || productId.isBlank())
      throw new IllegalArgumentException("productId is required");
  }
}
