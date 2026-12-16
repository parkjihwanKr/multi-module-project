package com.memecommerce.commerce.catalog.infra.repository;

import static org.junit.jupiter.api.Assertions.*;
import com.memecommerce.commerce.catalog.domain.exception.CommerceCatalogCustomException;
import com.memecommerce.commerce.catalog.port.usecase.command.MarkCommerceCatalogPolicyViolationCommand;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

class CommerceCatalogModerationDdbAdapterV1Test {
  @Test void atomicallyHidesCatalogAndUpdatesBothStatusIndexesWithoutTouchingBoost() {
    var captured = new AtomicReference<UpdateItemRequest>();
    var client = (DynamoDbClient) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{DynamoDbClient.class}, (proxy, method, args) -> {
      if (method.getName().equals("updateItem")) {
        captured.set((UpdateItemRequest) args[0]);
        return UpdateItemResponse.builder().build();
      }
      throw new UnsupportedOperationException(method.getName());
    });
    new CommerceCatalogModerationDdbAdapterV1(client, "catalog").markPolicyViolation(
        new MarkCommerceCatalogPolicyViolationCommand("EMOJI#p1", "admin", Instant.EPOCH, "EMOJI_ITEM"));
    var request = captured.get();
    assertTrue(request.conditionExpression().contains("attribute_exists"));
    assertEquals("EMOJI_ITEM#POLICY_VIOLATION", request.expressionAttributeValues().get(":catalogStatus").s());
    assertEquals("EMOJI#POLICY_VIOLATION", request.expressionAttributeValues().get(":sourceStatus").s());
    assertFalse(request.expressionAttributeValues().get(":hidden").bool());
    assertFalse(request.updateExpression().contains("searchBoostScore"));
  }

  @Test void missingCatalogReturnsNotFoundInsteadOfCreatingPartialItem() {
    var client = (DynamoDbClient) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{DynamoDbClient.class}, (proxy, method, args) -> {
      if (method.getName().equals("updateItem")) throw ConditionalCheckFailedException.builder().message("missing").build();
      throw new UnsupportedOperationException(method.getName());
    });
    var failure = assertThrows(CommerceCatalogCustomException.class, () ->
        new CommerceCatalogModerationDdbAdapterV1(client, "catalog").markPolicyViolation(
            new MarkCommerceCatalogPolicyViolationCommand("PRODUCT#missing", "admin", Instant.EPOCH, "PRODUCT")));
    assertEquals(404, failure.getStatus());
  }
}
