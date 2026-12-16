package com.memecommerce.file.infra.event.role;

import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.infra.ddb.mapper.FileItemMapper;
import com.memecommerce.file.infra.ddb.schema.FileDdbSchema;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.BatchWriteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.BatchWriteItemResponse;
import software.amazon.awssdk.services.dynamodb.model.DeleteRequest;
import software.amazon.awssdk.services.dynamodb.model.PutRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.WriteRequest;

public final class RoleProofFileEventDdbAdapter {
  private static final int BATCH_SIZE = 25;
  private final DynamoDbClient dynamoDb;
  private final String tableName;

  public RoleProofFileEventDdbAdapter(DynamoDbClient dynamoDb, String tableName) {
    this.dynamoDb = dynamoDb;
    this.tableName = tableName;
  }

  public List<UploadFile> listByUserAndRoleDoc(String sub) {
    QueryRequest request =
        QueryRequest.builder()
            .tableName(tableName)
            .keyConditionExpression("#sub = :sub AND begins_with(#fileId, :type)")
            .expressionAttributeNames(
                Map.of(
                    "#sub", FileDdbSchema.FIELD_USER_SUB, "#fileId", FileDdbSchema.FIELD_FILE_ID))
            .expressionAttributeValues(
                Map.of(
                    ":sub", AttributeValue.fromS(sub),
                    ":type", AttributeValue.fromS(FileConstant.ROLE_DOC + "#")))
            .build();
    List<UploadFile> result = new ArrayList<>();
    Map<String, AttributeValue> lastEvaluatedKey = null;
    do {
      QueryResponse response =
          dynamoDb.query(request.toBuilder().exclusiveStartKey(lastEvaluatedKey).build());
      response.items().stream().map(FileItemMapper::toDomain).forEach(result::add);
      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());
    return List.copyOf(result);
  }

  public void putAll(List<UploadFile> files) {
    batchWrite(
        files.stream()
            .map(
                file ->
                    WriteRequest.builder()
                        .putRequest(PutRequest.builder().item(FileItemMapper.toItem(file)).build())
                        .build())
            .toList());
  }

  public void deleteAll(String sub, List<String> fileIds) {
    batchWrite(
        fileIds.stream()
            .map(
                fileId ->
                    WriteRequest.builder()
                        .deleteRequest(
                            DeleteRequest.builder().key(FileItemMapper.pk(sub, fileId)).build())
                        .build())
            .toList());
  }

  private void batchWrite(List<WriteRequest> writes) {
    for (int from = 0; from < writes.size(); from += BATCH_SIZE) {
      int to = Math.min(from + BATCH_SIZE, writes.size());
      BatchWriteItemResponse response =
          dynamoDb.batchWriteItem(
              BatchWriteItemRequest.builder()
                  .requestItems(Map.of(tableName, new ArrayList<>(writes.subList(from, to))))
                  .build());
      Map<String, List<WriteRequest>> unprocessed = response.unprocessedItems();
      while (unprocessed != null && !unprocessed.isEmpty()) {
        response =
            dynamoDb.batchWriteItem(
                BatchWriteItemRequest.builder().requestItems(unprocessed).build());
        unprocessed = response.unprocessedItems();
      }
    }
  }
}
