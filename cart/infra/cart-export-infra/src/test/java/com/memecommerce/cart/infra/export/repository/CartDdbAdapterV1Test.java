package com.memecommerce.cart.infra.export.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

import com.memecommerce.cart.infra.export.validator.CartOutboundValidator;
import com.memecommerce.cart.port.export.usecase.command.ConfirmCartPaymentCommand;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

class CartDdbAdapterV1Test {
  @Test
  void confirmPaymentUpdatesOnlyTheTwoCartItemsFromOrderLines() {
    DynamoDbClient ddb = mock(DynamoDbClient.class);
    CartDdbAdapterV1 adapter = new CartDdbAdapterV1(ddb, "carts", new CartOutboundValidator());

    adapter.confirmPayment(ConfirmCartPaymentCommand.of("order-1", "buyer", List.of(
        new ConfirmCartPaymentCommand.Item("cart-1", "PRODUCT", "product-1", 2),
        new ConfirmCartPaymentCommand.Item("cart-2", "MEME_EMOJI", "meme-1", 1))));

    ArgumentCaptor<UpdateItemRequest> requests = ArgumentCaptor.forClass(UpdateItemRequest.class);
    verify(ddb, times(2)).updateItem(requests.capture());
    assertEquals(List.of("cart-1", "cart-2"), requests.getAllValues().stream()
        .map(request -> request.key().get("id").s()).toList());
    assertEquals("MEME-EMOJI", requests.getAllValues().get(1)
        .expressionAttributeValues().get(":type").s());
    assertTrue(requests.getAllValues().stream().allMatch(request ->
        request.conditionExpression().contains("#userSub = :sub")
            && request.updateExpression().contains("#checkoutOrderId = :orderId")));
    assertTrue(requests.getAllValues().stream()
        .allMatch(request -> !request.conditionExpression().contains("#quantity")));
  }

  @Test
  void confirmPaymentReleasesTheActiveTargetMarker() {
    DynamoDbClient ddb = mock(DynamoDbClient.class);
    when(ddb.getItem(any(GetItemRequest.class))).thenReturn(GetItemResponse.builder()
        .item(Map.of("targetCartId", AttributeValue.fromS("cart-1"))).build());
    CartDdbAdapterV1 adapter = new CartDdbAdapterV1(ddb, "carts", new CartOutboundValidator());

    adapter.confirmPayment(ConfirmCartPaymentCommand.of("order-1", "buyer", List.of(
        new ConfirmCartPaymentCommand.Item("cart-1", "EMOJI", "emoji-1", 1))));

    ArgumentCaptor<TransactWriteItemsRequest> request =
        ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(request.capture());
    assertEquals("CART_ACTIVE#buyer#EMOJI#emoji-1",
        request.getValue().transactItems().get(1).delete().key().get("id").s());
  }
}
