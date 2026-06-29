package com.memecommerce.memeemoji.infra.ddb.support;

import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.infra.ddb.schema.MemeEmojiDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class MemeEmojiRepositorySupport {
  private MemeEmojiRepositorySupport(){}
  public static String requireTable(String table) {
    if (table == null || table.isBlank())
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.INFRA_CONFIGURATION_ERROR, "MemeEmojiTable");
    return table;
  }

  public static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.INFRA_CONFIGURATION_ERROR, "dynamoDbClient");
    return dynamoDbClient;
  }

  public static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank())
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.INVALID_ARGUMENT, "id");
    return Map.of(MemeEmojiDdbSchema.FIELD_ID, AttributeValue.fromS(id));
  }
}
