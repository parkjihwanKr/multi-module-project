package com.memecommerce.commerce.catalog.infra.export.repository;

import com.memecommerce.commerce.catalog.infra.export.constants.ChatbotCatalogDdbExpressions;
import com.memecommerce.commerce.catalog.port.export.usecase.query.GetChatbotCatalogQuery;
import java.util.Map;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChatbotCatalogQueryDdbAdapterV1Test {
  @Test
  void onlyOnSaleAndComingSoonSearchableItemsArePublic() {
    var client = mock(DynamoDbClient.class);
    var adapter = new ChatbotCatalogQueryDdbAdapterV1(client, "catalog");
    for (String status : new String[] {"ON_SALE", "COMING_SOON", "TEMPORARILY_SOLD_OUT", "SOLD_OUT", "DELETED", "REVIEW_PENDING"}) {
      when(client.getItem(org.mockito.ArgumentMatchers.<Consumer<GetItemRequest.Builder>>any()))
          .thenReturn(GetItemResponse.builder().item(Map.of(
              "id", AttributeValue.fromS("PRODUCT#p"), "status", AttributeValue.fromS(status),
              "searchable", AttributeValue.fromBool(true), "sourceType", AttributeValue.fromS("PRODUCT"),
              "sourceId", AttributeValue.fromS("p"), "name", AttributeValue.fromS("후드"), "price", AttributeValue.fromN("100"))).build());
      var result = adapter.getPublicCandidate(GetChatbotCatalogQuery.of("PRODUCT#p"));
      assertEquals(status.equals("ON_SALE") || status.equals("COMING_SOON"), result.isPresent(), status);
      result.ifPresent(item -> assertEquals(status, item.getStatus()));
    }
    var captor = ArgumentCaptor.forClass(Consumer.class);
    verify(client, times(6)).getItem(captor.capture());
    var builder = GetItemRequest.builder();
    ((Consumer<GetItemRequest.Builder>) captor.getValue()).accept(builder);
    assertTrue(builder.build().consistentRead());
    assertEquals(ChatbotCatalogDdbExpressions.PROJECTION_CANDIDATE, builder.build().projectionExpression());
  }
}
