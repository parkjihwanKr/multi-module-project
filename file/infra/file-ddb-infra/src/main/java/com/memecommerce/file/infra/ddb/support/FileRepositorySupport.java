package com.memecommerce.file.infra.ddb.support;

import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.infra.ddb.schema.FileDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class FileRepositorySupport {
  private FileRepositorySupport() {}

  public static String requireTable(String table) {
    if (table == null || table.isBlank())
      throw new FileCustomException(FileExceptionCode.REQUIRED_TABLE);
    return table;
  }

  public static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null)
      throw new FileCustomException(FileExceptionCode.REQUIRED_DDB_CLIENT);
    return dynamoDbClient;
  }

  public static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank())
      throw new FileCustomException(FileExceptionCode.INVALID_ARGUMENT, "id");
    return Map.of(FileDdbSchema.FIELD_ID, AttributeValue.fromS(id));
  }
}
