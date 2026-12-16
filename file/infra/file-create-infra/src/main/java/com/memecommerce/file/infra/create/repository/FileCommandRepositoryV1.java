package com.memecommerce.file.infra.create.repository;

import com.memecommerce.file.domain.entity.UploadFile;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.infra.ddb.mapper.FileItemMapper;
import com.memecommerce.file.infra.ddb.schema.FileDdbSchema;
import com.memecommerce.file.infra.ddb.support.FileRepositorySupport;
import java.util.HashMap;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

public class FileCommandRepositoryV1 {

  private final DynamoDbClient dynamoDbClient;
  private final String table;

  public FileCommandRepositoryV1(DynamoDbClient dynamoDbClient, String table) {
    this.dynamoDbClient = FileRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = FileRepositorySupport.requireTable(table);
  }

  public void create(UploadFile file, String originalFilename) {
    validate(file);

    Map<String, AttributeValue> item = new HashMap<>(FileItemMapper.toItem(file));
    putS(item, "originalFilename", originalFilename);

    PutItemRequest request =
        PutItemRequest.builder()
            .tableName(table)
            .item(item)
            .conditionExpression("attribute_not_exists(#pk) AND attribute_not_exists(#sk)")
            .expressionAttributeNames(
                Map.of(
                    "#pk", FileDdbSchema.FIELD_USER_SUB,
                    "#sk", FileDdbSchema.FIELD_FILE_ID))
            .build();

    dynamoDbClient.putItem(request);
  }

  private void validate(UploadFile file) {
    if (file == null) {
      throw FileCustomException.invalidArgument("file is required");
    }
    requireNonBlank("userSub", file.getUserSub());
    requireNonBlank("fileId", file.getFileId());
    requireNonBlank("pubId", file.getPubId());
    requireNonBlank("key", file.getKey());
    requireNonBlank("contentType", file.getContentType());
    if (file.getFileType() == null) {
      throw FileCustomException.invalidArgument("fileType is required");
    }
    if (file.getSize() == null || file.getSize() < 1) {
      throw FileCustomException.invalidArgument("size must be positive");
    }
    if (file.getCreatedAt() == null) {
      throw FileCustomException.invalidArgument("createdAt is required");
    }
  }

  private static void requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw FileCustomException.invalidArgument(fieldName + " is required");
    }
  }

  private static void putS(Map<String, AttributeValue> item, String name, String value) {
    if (value != null && !value.isBlank()) {
      item.put(name, AttributeValue.fromS(value.trim()));
    }
  }
}
