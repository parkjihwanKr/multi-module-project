package com.memecommerce.emoji.item.entitlement.infra.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.memecommerce.emoji.item.entitlement.infra.ddb.schema.EmojiItemEntitlementDdbSchema;
import com.memecommerce.emoji.item.entitlement.port.usecase.command.GrantPurchasedEmojiItemEntitlementCommand;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

class EmojiItemEntitlementCommandOutboundDdbAdapterV1Test {
  @ParameterizedTest
  @ValueSource(strings = {"EMOJI", "MEME_EMOJI"})
  void grantIfAbsent_putsOwnedEntitlementRow(String itemType) {
    DynamoDbClient dynamoDbClient = mock(DynamoDbClient.class);
    EmojiItemEntitlementCommandOutboundDdbAdapterV1 adapter =
        new EmojiItemEntitlementCommandOutboundDdbAdapterV1(dynamoDbClient, "emoji-item-entitlements");

    adapter.grantIfAbsent(GrantPurchasedEmojiItemEntitlementCommand.of(
        "order-1", "payment-1", "user-1", itemType, "item-1", "confirm-key-1",
        "cover.png", List.of("cover.png", "image.png"), true, "이모지", "설명"),
        Instant.parse("2026-08-21T00:00:00Z"));

    ArgumentCaptor<PutItemRequest> captor = ArgumentCaptor.forClass(PutItemRequest.class);
    verify(dynamoDbClient).putItem(captor.capture());
    PutItemRequest request = captor.getValue();
    assertEquals("emoji-item-entitlements", request.tableName());
    assertEquals("EMOJI_ITEM_ENTITLEMENT#order-1", request.item().get(EmojiItemEntitlementDdbSchema.FIELD_ID).s());
    assertEquals(itemType, request.item().get(EmojiItemEntitlementDdbSchema.FIELD_ITEM_TYPE).s());
    assertEquals("OWNED", request.item().get(EmojiItemEntitlementDdbSchema.FIELD_STATUS).s());
    assertEquals("payment-1", request.item().get(EmojiItemEntitlementDdbSchema.FIELD_PAYMENT_ID).s());
    assertEquals("cover.png", request.item().get(EmojiItemEntitlementDdbSchema.FIELD_EMOJI_ITEM_COVER_IMAGE_KEY).s());
    assertEquals("image.png", request.item().get(EmojiItemEntitlementDdbSchema.FIELD_EMOJI_ITEM_IMAGE_KEY_LIST).l().get(1).s());
    assertEquals(true, request.item().get(EmojiItemEntitlementDdbSchema.FIELD_IS_DERIVATIVE).bool());
  }
}
