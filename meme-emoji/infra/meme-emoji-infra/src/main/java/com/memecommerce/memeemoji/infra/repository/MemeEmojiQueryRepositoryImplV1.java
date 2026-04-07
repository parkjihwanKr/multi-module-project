package com.memecommerce.memeemoji.infra.repository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.memeemoji.infra.validator.MemeEmojiValidator;
import com.memecommerce.memeemoji.repository.MemeEmojiQueryRepositoryV1;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

@RequiredArgsConstructor
public class MemeEmojiQueryRepositoryImplV1 implements MemeEmojiQueryRepositoryV1 {
  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final ObjectMapper objectMapper;
  private final MemeEmojiValidator validator;
}
