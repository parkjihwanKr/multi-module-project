package com.memecommerce.file.infra.repository;

import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.infra.command.FileCleanupCommand;
import com.memecommerce.file.infra.ddb.schema.FileDdbSchema;
import com.memecommerce.file.infra.ddb.support.FileRepositorySupport;
import com.memecommerce.file.infra.validator.FileValidator;
import com.memecommerce.file.port.usecase.result.GetFileOutboxResult.Target;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.BatchWriteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.DeleteRequest;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.WriteRequest;

public class FileRepositoryImplV1 {

  private static final int DDB_BATCH_WRITE_LIMIT = 25;
  private static final int MAX_RETRY_COUNT = 3;

  private final DynamoDbClient dynamoDbClient;
  private final String tableName;
  private final FileValidator fileValidator;

  public FileRepositoryImplV1(
      DynamoDbClient dynamoDbClient,
      String tableName,
      FileValidator fileValidator
  ) {
    this.dynamoDbClient = FileRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.tableName = FileRepositorySupport.requireTable(tableName);
    this.fileValidator = requireFileValidator(fileValidator);
  }

  public void cleanup(FileCleanupCommand command) {
    if (command == null) return;

    List<Target> targets = command.getTargets();
    if (targets == null || targets.isEmpty()) return;

    List<WriteRequest> requests = new ArrayList<>();

    for (Target target : targets) {
      if (target == null) continue;

      String pk = fileValidator.requireCleanupTargetPk(target.getPk());
      String sk = fileValidator.requireCleanupTargetSk(target.getSk());

      requests.add(WriteRequest.builder()
          .deleteRequest(DeleteRequest.builder()
              .key(key(pk, sk))
              .build())
          .build());

      if (requests.size() == DDB_BATCH_WRITE_LIMIT) {
        batchWrite(requests);
        requests.clear();
      }
    }

    if (!requests.isEmpty()) {
      batchWrite(requests);
    }
  }

  private void batchWrite(List<WriteRequest> requests) {
    if (requests == null || requests.isEmpty()) return;

    try {
      Map<String, List<WriteRequest>> requestItems = new HashMap<>();
      requestItems.put(tableName, List.copyOf(requests));

      BatchWriteItemRequest request = BatchWriteItemRequest.builder()
          .requestItems(requestItems)
          .build();

      Map<String, List<WriteRequest>> unprocessedItems =
          dynamoDbClient.batchWriteItem(request).unprocessedItems();

      retryUnprocessedItems(unprocessedItems);
    } catch (FileCustomException e) {
      throw e;
    } catch (DynamoDbException e) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_ARGUMENT,
          "파일 정리 중 DynamoDB 요청에 실패했습니다. message=" + safeMessage(e));
    } catch (Exception e) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_ARGUMENT,
          "파일 정리 중 알 수 없는 오류가 발생했습니다. message=" + safeMessage(e));
    }
  }

  private void retryUnprocessedItems(Map<String, List<WriteRequest>> unprocessedItems) {
    if (unprocessedItems == null || unprocessedItems.isEmpty()) return;

    Map<String, List<WriteRequest>> remaining = unprocessedItems;

    for (int i = 0; i < MAX_RETRY_COUNT; i++) {
      if (remaining == null || remaining.isEmpty()) return;

      BatchWriteItemRequest retryRequest = BatchWriteItemRequest.builder()
          .requestItems(remaining)
          .build();

      remaining = dynamoDbClient.batchWriteItem(retryRequest).unprocessedItems();
    }

    if (remaining != null && !remaining.isEmpty()) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_ARGUMENT,
          "파일 정리 대상 일부를 삭제하지 못했습니다.");
    }
  }

  private static FileValidator requireFileValidator(FileValidator fileValidator) {
    if (fileValidator == null) {
      throw new FileCustomException(
          FileExceptionCode.INVALID_ARGUMENT,
          "FileValidator는 필수입니다.");
    }
    return fileValidator;
  }

  private static Map<String, AttributeValue> key(String pk, String sk) {
    return Map.of(
        FileDdbSchema.FIELD_USER_SUB, AttributeValue.fromS(pk),
        FileDdbSchema.FIELD_FILE_ID, AttributeValue.fromS(sk)
    );
  }

  private static String safeMessage(Exception e) {
    String message = e == null ? "" : e.getMessage();
    if (message == null) return "";
    return message.length() > 500 ? message.substring(0, 500) : message;
  }
}
