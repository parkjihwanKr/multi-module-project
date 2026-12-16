package com.memecommerce.commerce.catalog.infra.search.repository;

import com.memecommerce.commerce.catalog.port.search.service.CommerceCatalogNameSearchServiceV1.TitleCandidate;
import com.memecommerce.commerce.catalog.port.search.usecase.query.GetCommerceCatalogNamePageQuery;
import com.memecommerce.common.pagination.PageResult;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;

public final class CommerceCatalogNameQueryDdbAdapterV1 {

  private static final String INDEX_NAME = "SearchNameIndex";

  private final DynamoDbClient client;
  private final String table;

  public CommerceCatalogNameQueryDdbAdapterV1(DynamoDbClient client, String table) {
    this.client = Objects.requireNonNull(client);
    if (table == null || table.isBlank()) {
      throw new IllegalArgumentException("카탈로그 테이블 이름은 필수입니다.");
    }
    this.table = table;
  }

  public PageResult<TitleCandidate> getPublicTitlePage(String sourceStatus, String cursor, int limit) {
    // SourceStatusUpdatedAtIndex에서 유형과 판매 상태가 일치하는 한 파티션을 조회한다.
    // 응답에는 ID와 이름만 담고 부분 이름·숫자 비교는 애플리케이션에서 수행한다.
    var status = AttributeValue.fromS(sourceStatus);
    var request = QueryRequest.builder()
        .tableName(table)
        .indexName("SourceStatusUpdatedAtIndex")
        .keyConditionExpression("#sourceStatus = :sourceStatus")
        .filterExpression("attribute_exists(#name) AND (attribute_not_exists(#searchable) OR #searchable = :true)")
        .expressionAttributeNames(Map.of("#sourceStatus", "sourceStatus", "#id", "id",
            "#name", "name", "#searchable", "searchable"))
        .expressionAttributeValues(Map.of(":sourceStatus", status, ":true", AttributeValue.fromBool(true)))
        .projectionExpression("#id, #name")
        .limit(limit);
    // 이어서 읽으려면 GSI 파티션 키와 정렬 키, 원본 테이블의 ID를 함께 복원한다.
    if (!cursor.isEmpty()) {
      var key = cursor.split("\\|", 2);
      request.exclusiveStartKey(Map.of("sourceStatus", status,
          "updatedAt", AttributeValue.fromS(key[0]), "id", AttributeValue.fromS(key[1])));
    }

    var response = client.query(request.build());
    var candidates = response.items().stream()
        .map(item -> new TitleCandidate(item.get("id").s(), item.get("name").s()))
        .toList();
    // 필터에 걸려 이번 페이지가 비어 있어도 DynamoDB 키가 남아 있으면 다음 페이지를 읽는다.
    var last = response.lastEvaluatedKey();
    String next = last.isEmpty() ? null : last.get("updatedAt").s() + "|" + last.get("id").s();
    return PageResult.of(candidates, next, next != null);
  }

  public PageResult<String> getExactNamePage(GetCommerceCatalogNamePageQuery query) {
    // SearchNameIndex는 전체 이름의 해시가 같은 상품만 조회하며 후보 ID만 읽는다.
    var request =
        QueryRequest.builder()
            .tableName(table)
            .indexName(INDEX_NAME)
            .keyConditionExpression("#nameKey = :nameKey")
            .expressionAttributeNames(Map.of("#nameKey", "searchNameKey", "#id", "id"))
            .expressionAttributeValues(Map.of(":nameKey", AttributeValue.fromS(query.getNameKey())))
            .projectionExpression("#id")
            .limit(query.getLimit());
    // 해시 파티션은 같은 값이므로 마지막 ID와 조합해 이전 페이지의 종료 키를 복원한다.
    if (!query.getAfterCatalogId().isEmpty()) {
      request.exclusiveStartKey(
          Map.of(
              "searchNameKey", AttributeValue.fromS(query.getNameKey()),
              "id", AttributeValue.fromS(query.getAfterCatalogId())));
    }

    var response = client.query(request.build());
    var ids = response.items().stream().map(item -> item.get("id").s()).toList();
    String nextId =
        response.hasLastEvaluatedKey() ? response.lastEvaluatedKey().get("id").s() : null;
    return PageResult.of(ids, nextId, nextId != null);
  }
}
