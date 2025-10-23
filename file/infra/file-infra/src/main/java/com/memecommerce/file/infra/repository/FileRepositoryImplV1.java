// FileRepositoryImplV1.java
package com.memecommerce.file.infra.repository;

import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.repository.FileRepositoryV1;
import java.util.ArrayList;
import java.util.List;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.DeleteItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.Page;
import software.amazon.awssdk.enhanced.dynamodb.model.PageIterable;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;

public class FileRepositoryImplV1 implements FileRepositoryV1 {
  private final DynamoDbTable<UploadFile> table;

  public FileRepositoryImplV1(DynamoDbEnhancedClient enhanced, String tableName) {
    this.table = enhanced.table(tableName, TableSchema.fromImmutableClass(UploadFile.class));
  }

  @Override
  public List<UploadFile> listByUserAndType(String userSub, String fileType) {
    if (userSub == null || userSub.isBlank())
      throw new IllegalArgumentException("userSub required");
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
      if (item.getUserSub() == null || item.getUserSub().isBlank())
        throw new IllegalArgumentException("userSub required");
      if (item.getFileId() == null || item.getFileId().isBlank())
        throw new IllegalArgumentException("fileId required");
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
}
