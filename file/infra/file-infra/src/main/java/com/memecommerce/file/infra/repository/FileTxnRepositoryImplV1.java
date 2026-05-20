package com.memecommerce.file.infra.repository;

import static com.memecommerce.file.infra.constants.FileDdbConstants.BATCH_WRITE_SIZE;
import static com.memecommerce.file.infra.mapper.FileItemMapper.pk;
import static com.memecommerce.file.infra.mapper.FileItemMapper.toItem;

import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.infra.validator.FileValidator;
import com.memecommerce.file.port.repository.FileTxnRepositoryV1;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.BatchWriteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.BatchWriteItemResponse;
import software.amazon.awssdk.services.dynamodb.model.DeleteRequest;
import software.amazon.awssdk.services.dynamodb.model.PutRequest;
import software.amazon.awssdk.services.dynamodb.model.WriteRequest;

public class FileTxnRepositoryImplV1 implements FileTxnRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final FileValidator validator;

  public FileTxnRepositoryImplV1(
      DynamoDbClient dynamoDbClient,
      String table,
      FileValidator validator) {
    this.validator = Objects.requireNonNull(validator);
    this.validator.requireDynamoDbClient(dynamoDbClient);
    this.dynamoDbClient = dynamoDbClient;
    this.table = this.validator.requireNonBlank("table", table);
  }

  @Override
  public void putAll(List<UploadFile> newItems) {
    if (newItems == null || newItems.isEmpty()) return;

    List<WriteRequest> writes = new ArrayList<>();
    for (UploadFile item : newItems) {
      if (item == null) continue;
      writes.add(WriteRequest.builder()
          .putRequest(PutRequest.builder().item(toItem(item)).build())
          .build());

      if (writes.size() == BATCH_WRITE_SIZE) {
        batchWrite(writes);
        writes.clear();
      }
    }

    if (!writes.isEmpty()) {
      batchWrite(writes);
    }
  }

  @Override
  public void deleteAll(String sub, List<String> oldIds) {
    String userSub = validator.requireNonBlank("userSub", sub);
    if (oldIds == null || oldIds.isEmpty()) return;

    List<WriteRequest> writes = new ArrayList<>();
    for (String fileId : oldIds) {
      String trimmedFileId = validator.trimToNull(fileId);
      if (trimmedFileId == null) continue;
      writes.add(deleteWrite(userSub, trimmedFileId));
      if (writes.size() == BATCH_WRITE_SIZE) {
        batchWrite(writes);
        writes.clear();
      }
    }

    if (!writes.isEmpty()) {
      batchWrite(writes);
    }
  }

  @Override
  public void deleteAllByPkAndSk(List<String> pkList, List<String> skList) {
    validator.requireSameSize("pkList", pkList, "skList", skList);
    if (pkList.isEmpty()) return;

    List<WriteRequest> writes = new ArrayList<>();
    for (int i = 0; i < pkList.size(); i++) {
      String pk = validator.trimToNull(pkList.get(i));
      String sk = validator.trimToNull(skList.get(i));
      if (pk == null || sk == null) continue;
      writes.add(deleteWrite(pk, sk));
      if (writes.size() == BATCH_WRITE_SIZE) {
        batchWrite(writes);
        writes.clear();
      }
    }

    if (!writes.isEmpty()) {
      batchWrite(writes);
    }
  }

  private void batchWrite(List<WriteRequest> writes) {
    BatchWriteItemResponse response = dynamoDbClient.batchWriteItem(
        BatchWriteItemRequest.builder().requestItems(Map.of(table, List.copyOf(writes))).build());

    Map<String, List<WriteRequest>> unprocessed = response.unprocessedItems();
    while (unprocessed != null && !unprocessed.isEmpty()) {
      response = dynamoDbClient.batchWriteItem(
          BatchWriteItemRequest.builder().requestItems(unprocessed).build());
      unprocessed = response.unprocessedItems();
    }
  }

  private static WriteRequest deleteWrite(String pk, String sk) {
    return WriteRequest.builder()
        .deleteRequest(DeleteRequest.builder().key(pk(pk, sk)).build())
        .build();
  }
}
