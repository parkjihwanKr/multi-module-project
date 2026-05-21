package com.memecommerce.emoji.infra.repository;

import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.infra.codec.EmojiCursorCodec;
import com.memecommerce.emoji.infra.constants.EmojiDdbConstants;
import com.memecommerce.emoji.infra.validator.EmojiValidator;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

public class EmojiRepositorySupport {
  private EmojiRepositorySupport(){}
  static String requireTable(String table) {
    if (table == null || table.isBlank())
      throw new EmojiCustomException(EmojiExceptionCode.INFRA_CONFIGURATION_ERROR, "emojiTable");
    return table;
  }

  static DynamoDbClient requireDynamoDbClient(DynamoDbClient dynamoDbClient) {
    if (dynamoDbClient == null)
      throw new EmojiCustomException(EmojiExceptionCode.INFRA_CONFIGURATION_ERROR, "dynamoDbClient");
    return dynamoDbClient;
  }

  static EmojiCursorCodec requireEmojiCursorCodec(EmojiCursorCodec emojiCursorCodec) {
    if (emojiCursorCodec == null)
      throw new EmojiCustomException(EmojiExceptionCode.INFRA_CONFIGURATION_ERROR, "emojiCursorCodec");
    return emojiCursorCodec;
  }

  static EmojiValidator requireEmojiValidator(EmojiValidator emojiValidator) {
    if (emojiValidator == null)
      throw new EmojiCustomException(EmojiExceptionCode.INFRA_CONFIGURATION_ERROR, "emojiValidator");
    return emojiValidator;
  }

  static Map<String, AttributeValue> pk(String id) {
    if (id == null || id.isBlank())
      throw new EmojiCustomException(EmojiExceptionCode.INVALID_ARGUMENT, "id");
    return Map.of(EmojiDdbConstants.FIELD_ID, AttributeValue.fromS(id));
  }
}
