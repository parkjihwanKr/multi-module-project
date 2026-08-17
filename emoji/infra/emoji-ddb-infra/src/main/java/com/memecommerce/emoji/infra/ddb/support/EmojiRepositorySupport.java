package com.memecommerce.emoji.infra.ddb.support;

import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.ddb.schema.EmojiDdbSchema;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class EmojiRepositorySupport {
  private EmojiRepositorySupport(){}
  public static String requireTable(String table) {
    if (table == null || table.isBlank())
      throw new EmojiCustomException(EmojiExceptionCode.INFRA_CONFIGURATION_ERROR, "emojiTable");
    return table;
  }

  public static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null)
      throw new EmojiCustomException(EmojiExceptionCode.INFRA_CONFIGURATION_ERROR, "dynamoDbClient");
    return dynamoDbClient;
  }

  public static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank())
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, "id");
    return Map.of(EmojiDdbSchema.FIELD_ID, AttributeValue.fromS(id));
  }
}
