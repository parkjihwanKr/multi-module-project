package com.memecommerce.file.infra.export.repository;

import static com.memecommerce.file.infra.ddb.mapper.FileItemMapper.pk;
import static com.memecommerce.file.infra.ddb.mapper.FileItemMapper.s;
import static com.memecommerce.file.infra.ddb.mapper.FileItemMapper.toDomain;
import static com.memecommerce.file.infra.export.constants.FileDdbExpressions.keyConditionPk;
import static com.memecommerce.file.infra.export.constants.FileDdbExpressions.keyConditionPkAndSkBeginsWith;
import static com.memecommerce.file.infra.export.constants.FileDdbExpressions.namesForPkAndSk;
import static com.memecommerce.file.infra.export.constants.FileDdbExpressions.valuePk;
import static com.memecommerce.file.infra.export.constants.FileDdbExpressions.valueSkPrefix;
import static com.memecommerce.file.infra.export.constants.FileDdbExpressions.filterKeyBeginsWithPrefix;
import static com.memecommerce.file.infra.export.constants.FileDdbExpressions.keyConditionPubId;
import static com.memecommerce.file.infra.export.constants.FileDdbExpressions.namesForPubIdAndKey;
import static com.memecommerce.file.infra.export.constants.FileDdbExpressions.valuePrefix;
import static com.memecommerce.file.infra.export.constants.FileDdbExpressions.valuePubId;

import com.memecommerce.file.domain.entity.FileType;
import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.infra.ddb.entity.UploadFileDdbEntity;
import com.memecommerce.file.infra.ddb.mapper.FileItemMapper;
import com.memecommerce.file.infra.ddb.schema.FileDdbSchema;
import com.memecommerce.file.infra.ddb.support.FileRepositorySupport;
import com.memecommerce.file.infra.export.constants.FileDdbExpressions;
import com.memecommerce.file.infra.export.constants.FileDdbTokens;
import com.memecommerce.file.infra.export.validator.FileOutboundAdapterValidator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.BatchGetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.BatchGetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.BatchWriteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.BatchWriteItemResponse;
import software.amazon.awssdk.services.dynamodb.model.DeleteRequest;
import software.amazon.awssdk.services.dynamodb.model.KeysAndAttributes;
import software.amazon.awssdk.services.dynamodb.model.PutRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.WriteRequest;

public class FileDdbOutboundAdapterImplV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final FileOutboundAdapterValidator validator;

  public FileDdbOutboundAdapterImplV1(
      DynamoDbClient dynamoDbClient, String table, FileOutboundAdapterValidator validator) {
    this.dynamoDbClient = FileRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = FileRepositorySupport.requireTable(table);
    this.validator = validator;
  }

  public void putAll(List<UploadFile> newItems) {
    if (newItems == null || newItems.isEmpty()) return;

    List<WriteRequest> writes = new ArrayList<>();
    for (UploadFile item : newItems) {
      if (item == null) continue;
      writes.add(WriteRequest.builder()
          .putRequest(PutRequest.builder().item(FileItemMapper.toItem(item)).build())
          .build());

      if (writes.size() == FileDdbSchema.BATCH_WRITE_SIZE) {
        batchWrite(writes);
        writes.clear();
      }
    }

    if (!writes.isEmpty()) {
      batchWrite(writes);
    }
  }

  public List<UploadFile> listByUserAndType(String userSub, String fileType) {
    String trimmedUserSub = validator.trimToNull(userSub);
    if (trimmedUserSub == null) {
      return List.of();
    }

    QueryRequest.Builder builder = QueryRequest.builder()
        .tableName(table)
        .expressionAttributeNames(namesForPkAndSk())
        .expressionAttributeValues(Map.of(valuePk(), s(trimmedUserSub)))
        .consistentRead(false)
        .scanIndexForward(false);

    String trimmedFileType = validator.trimToNull(fileType);
    if (trimmedFileType == null) {
      builder.keyConditionExpression(keyConditionPk());
    } else {
      builder
          .keyConditionExpression(keyConditionPkAndSkBeginsWith())
          .expressionAttributeValues(
              Map.of(
                  valuePk(), s(trimmedUserSub),
                  valueSkPrefix(), s(trimmedFileType + "#")));
    }

    return queryAll(builder.build());
  }

  public List<UploadFile> findAllByUserAndKeys(String sub, List<String> cleanedKeys) {
    String userSub = validator.trimToNull(sub);
    if (userSub == null) return List.of();
    if (cleanedKeys == null || cleanedKeys.isEmpty()) return List.of();

    Map<String, AttributeValue> values = new HashMap<>();
    StringBuilder in = new StringBuilder();

    for (int i = 0; i < cleanedKeys.size(); i++) {
      String key = validator.trimToNull(cleanedKeys.get(i));
      if (key == null) continue;

      String token = ":k" + i;
      if (!in.isEmpty()) in.append(", ");
      in.append(token);
      values.put(token, s(key));
    }

    if (values.isEmpty()) return List.of();

    Map<String, AttributeValue> expressionValues = new HashMap<>();
    expressionValues.put(valuePk(), s(userSub));
    expressionValues.putAll(values);

    QueryRequest request = QueryRequest.builder()
        .tableName(table)
        .keyConditionExpression(keyConditionPk())
        .filterExpression(String.format(
            FileDdbExpressions.filterKeyInFormat(),
            in))
        .expressionAttributeNames(merge(
            Map.of(FileDdbTokens.NAME_PK,
                FileDdbSchema.FIELD_USER_SUB),
            FileDdbExpressions.namesForKeyFilter()))
        .expressionAttributeValues(expressionValues)
        .consistentRead(false)
        .build();

    return queryAll(request);
  }

  public void deleteAll(String sub, List<String> oldIds) {
    String userSub = validator.requireNonBlank("userSub", sub);
    if (oldIds == null || oldIds.isEmpty()) return;

    List<WriteRequest> writes = new ArrayList<>();
    for (String fileId : oldIds) {
      String trimmedFileId = validator.trimToNull(fileId);
      if (trimmedFileId == null) continue;

      writes.add(deleteWrite(userSub, trimmedFileId));

      if (writes.size() == FileDdbSchema.BATCH_WRITE_SIZE) {
        batchWrite(writes);
        writes.clear();
      }
    }

    if (!writes.isEmpty()) {
      batchWrite(writes);
    }
  }

  public Optional<UploadFile> getByPubId(String pubId) {
    String trimmedPubId = validator.trimToNull(pubId);
    if (trimmedPubId == null) {
      return Optional.empty();
    }

    String prefix = KeyStrategy.defaultFor(FileType.EMOJI_DRAFT_IMAGE, null)
        .prefixFor(trimmedPubId);

    QueryRequest request = QueryRequest.builder()
        .tableName(table)
        .indexName(UploadFileDdbEntity.PUB_ID_CREATED_AT_INDEX)
        .keyConditionExpression(keyConditionPubId())
        .filterExpression(filterKeyBeginsWithPrefix())
        .expressionAttributeNames(namesForPubIdAndKey())
        .expressionAttributeValues(
            Map.of(
                valuePubId(), s(trimmedPubId),
                valuePrefix(), s(prefix)))
        .scanIndexForward(false)
        .consistentRead(false)
        .build();

    Map<String, AttributeValue> lastEvaluatedKey = null;

    do {
      QueryRequest pageRequest = request.toBuilder()
          .exclusiveStartKey(lastEvaluatedKey)
          .build();

      QueryResponse response = dynamoDbClient.query(pageRequest);

      for (Map<String, AttributeValue> item : response.items()) {
        UploadFile file = toDomain(item);
        if (file != null) {
          return Optional.of(file);
        }
      }

      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());

    return Optional.empty();
  }

  public List<UploadFile> findAllByPkAndSk(List<String> pkList, List<String> skList) {
    validator.requireSameSize("pkList", pkList, "skList", skList);
    if (pkList.isEmpty()) return List.of();

    List<UploadFile> result = new ArrayList<>();
    for (int from = 0; from < pkList.size(); from += FileDdbSchema.BATCH_GET_SIZE) {
      int to = Math.min(from + FileDdbSchema.BATCH_GET_SIZE, pkList.size());
      List<Map<String, AttributeValue>> keys = new ArrayList<>();
      for (int i = from; i < to; i++) {
        String pk = validator.trimToNull(pkList.get(i));
        String sk = validator.trimToNull(skList.get(i));
        if (pk == null || sk == null) continue;
        keys.add(pk(pk, sk));
      }
      if (keys.isEmpty()) continue;

      BatchGetItemResponse response = dynamoDbClient.batchGetItem(
          BatchGetItemRequest.builder()
              .requestItems(Map.of(
                  table,
                  KeysAndAttributes.builder().keys(keys).build()))
              .build());

      response.responses().getOrDefault(table, List.of()).stream()
          .map(item -> toDomain(item))
          .forEach(result::add);
    }
    return result;
  }

  public void deleteAllByPkAndSk(List<String> pkList, List<String> skList) {
    validator.requireSameSize("pkList", pkList, "skList", skList);
    if (pkList.isEmpty()) return;

    List<WriteRequest> writes = new ArrayList<>();
    for (int i = 0; i < pkList.size(); i++) {
      String pk = validator.trimToNull(pkList.get(i));
      String sk = validator.trimToNull(skList.get(i));
      if (pk == null || sk == null) continue;
      writes.add(deleteWrite(pk, sk));
      if (writes.size() == FileDdbSchema.BATCH_WRITE_SIZE) {
        batchWrite(writes);
        writes.clear();
      }
    }

    if (!writes.isEmpty()) {
      batchWrite(writes);
    }
  }

  private WriteRequest deleteWrite(String userSub, String fileId) {
    return WriteRequest.builder()
        .deleteRequest(DeleteRequest.builder()
            .key(FileItemMapper.pk(userSub, fileId))
            .build())
        .build();
  }

  private void batchWrite(List<WriteRequest> writes) {
    BatchWriteItemResponse response = dynamoDbClient.batchWriteItem(
        BatchWriteItemRequest.builder()
            .requestItems(Map.of(table, List.copyOf(writes)))
            .build());

    Map<String, List<WriteRequest>> unprocessed = response.unprocessedItems();
    while (unprocessed != null && !unprocessed.isEmpty()) {
      response = dynamoDbClient.batchWriteItem(
          BatchWriteItemRequest.builder()
              .requestItems(unprocessed)
              .build());
      unprocessed = response.unprocessedItems();
    }
  }

  private List<UploadFile> queryAll(QueryRequest request) {
    List<UploadFile> out = new ArrayList<>();
    Map<String, AttributeValue> lastEvaluatedKey = null;

    do {
      QueryRequest pageRequest = request.toBuilder()
          .exclusiveStartKey(lastEvaluatedKey)
          .build();

      QueryResponse response = dynamoDbClient.query(pageRequest);

      response.items().stream()
          .map(item -> toDomain(item))
          .forEach(out::add);

      lastEvaluatedKey = response.lastEvaluatedKey();
    } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());

    return out;
  }

  private static Map<String, String> merge(
      Map<String, String> first,
      Map<String, String> second) {
    Map<String, String> result = new HashMap<>();
    result.putAll(first);
    result.putAll(second);
    return result;
  }

}