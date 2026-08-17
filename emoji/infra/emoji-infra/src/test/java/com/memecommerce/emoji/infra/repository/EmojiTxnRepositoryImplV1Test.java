package com.memecommerce.emoji.infra.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.infra.validator.EmojiValidator;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsResponse;

class EmojiTxnRepositoryImplV1Test {

  @Test
  void createsEmojiAndCatalogOutboxInOneTransaction() {
    AtomicReference<TransactWriteItemsRequest> capturedRequest = new AtomicReference<>();
    DynamoDbClient dynamoDbClient = (DynamoDbClient) Proxy.newProxyInstance(
        getClass().getClassLoader(),
        new Class<?>[] {DynamoDbClient.class},
        (proxy, method, arguments) -> {
          if ("transactWriteItems".equals(method.getName())) {
            capturedRequest.set((TransactWriteItemsRequest) arguments[0]);
            return TransactWriteItemsResponse.builder().build();
          }
          if ("serviceName".equals(method.getName())) {
            return "DynamoDb";
          }
          throw new UnsupportedOperationException(method.getName());
        });
    EmojiTxnRepositoryImplV1 repository = new EmojiTxnRepositoryImplV1(
        "emojis", "catalog-outbox", dynamoDbClient, new EmojiValidator());

    repository.create(emoji(), "{\"id\":\"emoji-id\"}", Instant.parse("2026-08-15T00:00:00Z"));

    TransactWriteItemsRequest request = capturedRequest.get();
    assertEquals(2, request.transactItems().size());
    assertEquals("emojis", request.transactItems().get(0).put().tableName());
    assertEquals("catalog-outbox", request.transactItems().get(1).put().tableName());
  }

  private static EmojiPack emoji() {
    Instant now = Instant.parse("2026-08-15T00:00:00Z");
    return EmojiPack.builder()
        .id("emoji-id")
        .ownerSub("owner-sub")
        .ownerNickname("owner")
        .name("emoji")
        .description("description")
        .status(EmojiPackStatus.REVIEW_PENDING)
        .tags(List.of(CatalogTag.DAILY))
        .price(BigDecimal.valueOf(1000L))
        .createdAt(now)
        .updatedAt(now)
        .saleStartAt(now)
        .saleEndAt(now.plusSeconds(3600L))
        .ver(1L)
        .build();
  }
}
