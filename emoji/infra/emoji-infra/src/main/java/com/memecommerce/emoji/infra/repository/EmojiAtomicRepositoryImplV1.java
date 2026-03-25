package com.memecommerce.emoji.infra.repository;

import static com.memecommerce.emoji.infra.constants.EmojiConstants.CONDITION_ATTRIBUTE_NOT_EXISTS_ID;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.CREATED_AT;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.DELETED_AT;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.DESCRIPTION;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.EMOJI_IMAGE_REFS;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.FILE_KEY;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.ID;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.IS_DELETED;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.MIME_TYPE;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.NAME;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.ORIGINAL_FILENAME;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.OWNER_SUB;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.PRIMARY;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.PRIMARY_IMAGE_KEY;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.SIZE;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.STATUS;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.UPDATED_AT;
import static com.memecommerce.emoji.infra.constants.EmojiConstants.VER;

import com.memecommerce.emoji.domain.entity.Emoji;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.port.repository.EmojiAtomicRepositoryV1;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

public class EmojiAtomicRepositoryImplV1 implements EmojiAtomicRepositoryV1 {
  private final String emojiTable;
  private final DynamoDbClient dynamoDbClient;

  public EmojiAtomicRepositoryImplV1(String emojiTable, DynamoDbClient dynamoDbClient) {
    this.emojiTable = emojiTable;
    this.dynamoDbClient = dynamoDbClient;
  }

  @Override
  public void create(Emoji emoji) {
    Map<String, AttributeValue> item = toItem(emoji);

    PutItemRequest putItemRequest = PutItemRequest.builder()
        .tableName(emojiTable)
        .item(item)
        .conditionExpression(CONDITION_ATTRIBUTE_NOT_EXISTS_ID)
        .build();

    dynamoDbClient.putItem(putItemRequest);
  }

  private Map<String, AttributeValue> toItem(Emoji emoji) {
    Map<String, AttributeValue> item = new HashMap<>();

    item.put(ID, AttributeValue.builder().s(emoji.getId()).build());
    item.put(OWNER_SUB, AttributeValue.builder().s(emoji.getOwnerSub()).build());
    item.put(NAME, AttributeValue.builder().s(emoji.getName()).build());
    item.put(DESCRIPTION, AttributeValue.builder().s(nullToEmpty(emoji.getDescription())).build());
    item.put(STATUS, AttributeValue.builder().s(emoji.getStatus().getCode()).build());
    item.put(CREATED_AT, AttributeValue.builder().s(emoji.getCreatedAt().toString()).build());
    item.put(UPDATED_AT, AttributeValue.builder().s(emoji.getUpdatedAt().toString()).build());
    item.put(IS_DELETED, AttributeValue.builder().bool(emoji.getIsDeleted()).build());

    if (emoji.getVer() != null)
      item.put(VER, AttributeValue.builder().n(String.valueOf(emoji.getVer())).build());
    if (emoji.getDeletedAt() != null)
      item.put(DELETED_AT, AttributeValue.builder().s(emoji.getDeletedAt().toString()).build());
    if (emoji.getPrimaryImageKey() != null && !emoji.getPrimaryImageKey().isBlank())
      item.put(PRIMARY_IMAGE_KEY, AttributeValue.builder().s(emoji.getPrimaryImageKey()).build());
    if (emoji.getEmojiImageRefs() != null && !emoji.getEmojiImageRefs().isEmpty()) {
      item.put(
          EMOJI_IMAGE_REFS,
          AttributeValue.builder().l(toEmojiImageRefAttributeValues(emoji.getEmojiImageRefs())).build()
      );
    }

    return item;
  }

  private List<AttributeValue> toEmojiImageRefAttributeValues(List<EmojiImageRef> imageRefs) {
    return imageRefs.stream()
        .map(this::toEmojiImageRefAttributeValue)
        .collect(Collectors.toList());
  }

  private AttributeValue toEmojiImageRefAttributeValue(EmojiImageRef imageRef) {
    Map<String, AttributeValue> map = new HashMap<>();

    map.put(FILE_KEY, AttributeValue.builder().s(imageRef.getFileKey()).build());
    map.put(ORIGINAL_FILENAME, AttributeValue.builder().s(nullToEmpty(imageRef.getOriginalFilename())).build());
    map.put(MIME_TYPE, AttributeValue.builder().s(nullToEmpty(imageRef.getMimeType())).build());
    map.put(PRIMARY, AttributeValue.builder().bool(Boolean.TRUE.equals(imageRef.isPrimary())).build());

    if (imageRef.getSize() != null)
      map.put(SIZE, AttributeValue.builder().n(String.valueOf(imageRef.getSize())).build());

    return AttributeValue.builder().m(map).build();
  }

  private String nullToEmpty(String value) {
    return value == null ? "" : value;
  }
}