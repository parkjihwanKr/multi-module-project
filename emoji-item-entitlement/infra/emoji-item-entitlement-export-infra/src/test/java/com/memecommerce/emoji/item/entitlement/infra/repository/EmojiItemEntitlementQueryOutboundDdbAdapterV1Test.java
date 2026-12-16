package com.memecommerce.emoji.item.entitlement.infra.repository;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;

class EmojiItemEntitlementQueryOutboundDdbAdapterV1Test {
  @Test
  void requiresCurrentOwnershipOfTheExactItemAndType() {
    DynamoDbClient client = mock(DynamoDbClient.class);
    when(client.getItem(any(GetItemRequest.class))).thenAnswer(invocation -> {
      GetItemRequest request = invocation.getArgument(0);
      assertTrue(request.consistentRead());
      String id = request.key().get("id").s();
      if (!"owned-row".equals(id) && !"refunded-row".equals(id)) {
        return GetItemResponse.builder().build();
      }
      return GetItemResponse.builder().item(Map.of(
          "userSub", AttributeValue.fromS("buyer"),
          "itemType", AttributeValue.fromS("EMOJI"),
          "itemId", AttributeValue.fromS("pack"),
          "status", AttributeValue.fromS("owned-row".equals(id) ? "OWNED" : "REFUNDED"))).build();
    });
    var adapter = new EmojiItemEntitlementQueryOutboundDdbAdapterV1(client, "entitlements");

    assertTrue(adapter.isOwned("owned-row", "buyer", "EMOJI", "pack"));
    assertFalse(adapter.isOwned("owned-row", "someone-else", "EMOJI", "pack"));
    assertFalse(adapter.isOwned("owned-row", "buyer", "MEME_EMOJI", "pack"));
    assertFalse(adapter.isOwned("owned-row", "buyer", "EMOJI", "other-pack"));
    assertFalse(adapter.isOwned("refunded-row", "buyer", "EMOJI", "pack"));
    assertFalse(adapter.isOwned("missing", "buyer", "EMOJI", "pack"));
    assertFalse(adapter.isOwned(null, "buyer", "EMOJI", "pack"));
  }
}
