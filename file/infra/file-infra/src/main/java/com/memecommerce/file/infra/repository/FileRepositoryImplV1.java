package com.memecommerce.file.infra.repository;

import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.port.repository.FileRepositoryV1;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.BatchGetItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.BatchGetResultPage;
import software.amazon.awssdk.enhanced.dynamodb.model.BatchGetResultPageIterable;
import software.amazon.awssdk.enhanced.dynamodb.model.BatchWriteItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.DeleteItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.PageIterable;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.ReadBatch;
import software.amazon.awssdk.enhanced.dynamodb.model.WriteBatch;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class FileRepositoryImplV1 implements FileRepositoryV1 {
  private final DynamoDbEnhancedClient enhanced;
  private final DynamoDbTable<UploadFile> table;

  public FileRepositoryImplV1(DynamoDbEnhancedClient enhanced, String tableName) {
    this.enhanced = enhanced;
    this.table = enhanced.table(tableName, TableSchema.fromImmutableClass(UploadFile.class));
  }

  @Override
  public List<UploadFile> listByUserAndType(String userSub, String fileType) {
    if (fileType == null || fileType.isBlank()) {
      return listByUserSub(userSub);
    }

    String prefix = fileType + "#";
    List<UploadFile> out = new ArrayList<>();

    PageIterable<UploadFile> pages = table.query(r -> r
        .queryConditional(
            QueryConditional.sortBeginsWith(
                Key.builder()
                    .partitionValue(userSub)
                    .sortValue(prefix)
                    .build()))
        .scanIndexForward(false)
        .consistentRead(false));

    for (Page<UploadFile> p : pages) out.addAll(p.items());
    return out;
  }

  @Override
  public void putAll(List<UploadFile> newItems) {
    if (newItems == null || newItems.isEmpty()) return;
    for (UploadFile item : newItems) {
      if (item == null) continue;
      table.putItem(item);
    }
  }
  @Override
  public void deleteAll(String sub, List<String> oldIds) {
    if (sub == null || sub.isBlank())
      throw new IllegalArgumentException("userSub required");
    if (oldIds == null || oldIds.isEmpty()) return;

    for (String fileId : oldIds) {
      if (fileId == null || fileId.isBlank()) continue;

      // 존재할 때만 삭제(안전) — 조건 불필요하면 DeleteItemEnhancedRequest 대신 table.deleteItem(Key...) 사용
      table.deleteItem(DeleteItemEnhancedRequest.builder()
          .key(initKey(sub, fileId))
          .conditionExpression(mustExistPkSk())
          .build());
    }
  }

  // pkList, skList에 해당하는 pk, sk는 일정한 순서를 가지기에, 원하는 product가 있음.
  @Override
  public void deleteAllByPkAndSk(List<String> pkList, List<String> skList) {
    if (pkList == null || skList == null || pkList.size() != skList.size()) {
      throw new IllegalArgumentException("pkList, skList 크기가 다릅니다.");
    }
    if (pkList.isEmpty()) return;

    // DDB BatchWriteItem은 테이블당 최대 25개까지 가능
    final int MAX_PER_BATCH = 25;

    for (int from = 0; from < pkList.size(); from += MAX_PER_BATCH) {
      int to = Math.min(from + MAX_PER_BATCH, pkList.size());

      WriteBatch.Builder<UploadFile> writeBatchBuilder =
          WriteBatch.builder(UploadFile.class)
              .mappedTableResource(table);

      for (int i = from; i < to; i++) {
        String pk = pkList.get(i);
        String sk = skList.get(i);
        assertKeys(pk, sk);

        writeBatchBuilder.addDeleteItem(k -> k.key(initKey(pk, sk)));
      }

      BatchWriteItemEnhancedRequest request = BatchWriteItemEnhancedRequest.builder()
          .writeBatches(writeBatchBuilder.build())
          .build();

      enhanced.batchWriteItem(request);
    }
  }

  @Override
  public List<UploadFile> findAllByUserAndKeys(String sub, List<String> cleanedKeys) {
    if (sub == null || sub.isBlank()) return List.of();
    if (cleanedKeys == null || cleanedKeys.isEmpty()) return List.of();

    // key IN (:k0, :k1, ...)
    Map<String, AttributeValue> values = new HashMap<>();
    StringBuilder in = new StringBuilder();
    for (int i = 0; i < cleanedKeys.size(); i++) {
      String token = ":k" + i;
      if (i > 0) in.append(", ");
      in.append(token);
      values.put(token, AttributeValue.builder().s(cleanedKeys.get(i)).build());
    }

    Expression filter = Expression.builder()
        .expression("#k IN (" + in + ")")
        .putExpressionName("#k", "key") // UploadFile의 S3 key attribute명이 "key"인 전제
        .expressionValues(values)
        .build();

    List<UploadFile> out = new ArrayList<>();
    PageIterable<UploadFile> pages = table.query(r -> r
        .queryConditional(QueryConditional.keyEqualTo(
            Key.builder().partitionValue(sub).build()))
        .filterExpression(filter)
        .consistentRead(false)
    );

    for (Page<UploadFile> p : pages)
      out.addAll(p.items());
    return out;
  }

  @Override
  public List<UploadFile> findAllByPkAndSk(
      List<String> pkList, List<String> skList) {
    if (pkList.isEmpty()) {
      return List.of();
    }

    // DynamoDB BatchGetItem은 테이블당 최대 100개까지 가능하므로,
    // 100개 단위로 잘라서 여러 번 호출 (3~5개면 사실 한 번에 끝)
    final int MAX_PER_BATCH = 100;
    List<UploadFile> result = new ArrayList<>();

    for (int from = 0; from < pkList.size(); from += MAX_PER_BATCH) {
      int to = Math.min(from + MAX_PER_BATCH, pkList.size());

      ReadBatch.Builder<UploadFile> readBatchBuilder =
          ReadBatch.builder(UploadFile.class)
              .mappedTableResource(table);

      for (int i = from; i < to; i++) {
        String pk = pkList.get(i);
        String sk = skList.get(i);
        assertKeys(pk, sk); // 기존 검증 그대로 활용

        Key key = initKey(pk, sk); // 기존 initKey 재사용 (Key.builder() 쓰고 있을 거라 가정)
        readBatchBuilder.addGetItem(key);
      }

      BatchGetItemEnhancedRequest request = BatchGetItemEnhancedRequest.builder()
          .readBatches(readBatchBuilder.build())
          .build();

      BatchGetResultPageIterable pages = enhanced.batchGetItem(request);

      // 결과에서 이 테이블에 해당하는 것만 꺼내서 리스트에 추가
      for (BatchGetResultPage page : pages) {
        page.resultsForTable(table).forEach(result::add);
      }
    }

    return result;
  }


  /** userSub 파티션으로 전체 조회 */
  private List<UploadFile> listByUserSub(String userSub) {
    List<UploadFile> out = new ArrayList<>();
    PageIterable<UploadFile> pages = table.query(r -> r
        .queryConditional(QueryConditional.keyEqualTo(Key.builder()
            .partitionValue(userSub).build()))
        .consistentRead(false));
    for (Page<UploadFile> p : pages) out.addAll(p.items());
    return out;
  }

  /** key 경로에서 파일 타입을 간단 추론(필요 시 규칙 추가) */
  private static String inferTypeFromKey(String key) {
    if (key.contains("/roles/credentials/")) return "role-doc";
    return null;
  }

  private Key initKey(String partitionKeyValue, String sortKeyValue){
    return Key.builder()
        .partitionValue(partitionKeyValue)
        .sortValue(sortKeyValue)
        .build();
  }

  private static Expression mustExistPkSk() {
    return Expression.builder()
        .expression("attribute_exists(#pk) AND attribute_exists(#sk)")
        .putExpressionName("#pk", "userSub")
        .putExpressionName("#sk", "fileId")
        .build();
  }

  private static void assertKeys(String pk, String sk) {
    if (pk == null || pk.isBlank())
      throw new IllegalArgumentException("file pk is required");
    if (sk == null || sk.isBlank())
      throw new IllegalArgumentException("file sk is required");
  }
}
