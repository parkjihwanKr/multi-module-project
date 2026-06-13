package com.memecommerce.memeemoji.infra.repository;

import com.memecommerce.memeemoji.domain.exception.MemeEmojiCustomException;
import com.memecommerce.memeemoji.domain.exception.MemeEmojiExceptionCode;
import com.memecommerce.memeemoji.infra.constants.MemeEmojiDdbSchema;
import com.memecommerce.memeemoji.infra.validator.MemeEmojiValidator;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class MemeEmojiRepositorySupport {
  private MemeEmojiRepositorySupport(){}
  static String requireTable(String table) {
    if (table == null || table.isBlank())
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.INFRA_CONFIGURATION_ERROR, "MemeEmojiTable");
    return table;
  }

  static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.INFRA_CONFIGURATION_ERROR, "dynamoDbClient");
    return dynamoDbClient;
  }
  

  static MemeEmojiValidator requireMemeEmojiValidator(MemeEmojiValidator MemeEmojiValidator) {
    if (MemeEmojiValidator == null)
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.INFRA_CONFIGURATION_ERROR, "MemeEmojiValidator");
    return MemeEmojiValidator;
  }

  static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank())
      throw new MemeEmojiCustomException(MemeEmojiExceptionCode.INVALID_ARGUMENT, "id");
    return Map.of(MemeEmojiDdbSchema.FIELD_ID, AttributeValue.fromS(id));
  }
}
