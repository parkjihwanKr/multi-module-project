package com.memecommerce.emoji.infra.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiImageStatus;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackCommissionRejectReason;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import com.memecommerce.emoji.infra.ddb.mapper.EmojiItemMapper;
import com.memecommerce.emoji.infra.mapper.CreateEmojiItemMapper;
import com.memecommerce.emoji.infra.mapper.EmojiTxnRequestMapper;
import com.memecommerce.emoji.infra.validator.EmojiValidator;
import com.memecommerce.emoji.port.usecase.command.ApproveEmojiPackCommand;
import com.memecommerce.emoji.port.usecase.decision.ApproveEmojiPackImageDecision;
import com.memecommerce.emoji.port.usecase.request.ApproveEmojiPackRequest;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.Update;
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
    assertEquals("emoji-id", request.transactItems().get(0).put().item().get("id").s());
    assertEquals("catalog-outbox", request.transactItems().get(1).put().tableName());
  }

  @Test
  void writesPackRejectionCodeSeparatelyFromImageDetails() {
    EmojiImageRef image = EmojiImageRef.builder()
        .id("image-id")
        .fileId("file-id")
        .fileKey("image.png")
        .originalFilename("image.png")
        .mimeType("image/png")
        .size(10L)
        .status(EmojiImageStatus.REJECTED)
        .rejectReason("License evidence required")
        .build();
    EmojiPack pack = emoji().toBuilder().emojiImageRefs(List.of(image)).build();
    ApproveEmojiPackImageDecision decision =
        ApproveEmojiPackImageDecision.of("image-id", false, "License evidence required");
    ApproveEmojiPackRequest request = ApproveEmojiPackRequest.of(
        pack.getId(), "reviewer", List.of(decision), "COPYRIGHT_CONCERN");
    ApproveEmojiPackCommand command = ApproveEmojiPackCommand.from(
        request, pack, List.of(image), EmojiPackStatus.REJECTED, "{}");

    Update update = EmojiTxnRequestMapper.buildApproveEmojiUpdate("emojis", command, pack.getUpdatedAt());

    assertEquals("commissionRejectReason", update.expressionAttributeNames().get("#commissionRejectReason"));
    assertEquals("COPYRIGHT_CONCERN", update.expressionAttributeValues().get(":commissionRejectReason").s());
    assertEquals(
        "License evidence required",
        update.expressionAttributeValues().get(":emojiImageRefs").l().get(0).m().get("rejectReason").s());
    Map<String, AttributeValue> storedItem = CreateEmojiItemMapper.toItem(pack);
    storedItem.put("status", AttributeValue.fromS("REJECTED"));
    assertNull(EmojiItemMapper.toDomain(storedItem).getCommissionRejectReason());

    storedItem.put("commissionRejectReason", update.expressionAttributeValues().get(":commissionRejectReason"));
    assertEquals(
        EmojiPackCommissionRejectReason.COPYRIGHT_CONCERN,
        EmojiItemMapper.toDomain(storedItem).getCommissionRejectReason());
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
