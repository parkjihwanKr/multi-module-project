package com.memecommerce.promotion.infra.export.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.memecommerce.promotion.port.export.usecase.command.PromotionImageCommand;
import com.memecommerce.promotion.port.export.usecase.command.SubmitPromotionFinalImageCommand;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

class PromotionOutboundDdbAdapterV1Test {

  @Test
  void finalImageSubmissionTransitionsFinalsPendingToRequesterPending() {
    AtomicReference<UpdateItemRequest> captured = new AtomicReference<>();
    DynamoDbClient dynamoDbClient = (DynamoDbClient) Proxy.newProxyInstance(
        getClass().getClassLoader(), new Class<?>[] {DynamoDbClient.class}, (proxy, method, args) -> {
          if ("updateItem".equals(method.getName())) {
            captured.set((UpdateItemRequest) args[0]);
            return UpdateItemResponse.builder().build();
          }
          if ("close".equals(method.getName())) return null;
          throw new UnsupportedOperationException(method.getName());
        });
    Instant now = Instant.parse("2026-09-18T00:00:00Z");
    PromotionOutboundDdbAdapterV1 adapter = new PromotionOutboundDdbAdapterV1(dynamoDbClient, "promotion");

    adapter.submitFinalImage(SubmitPromotionFinalImageCommand.forFinalsPending("promotion-1",
        new PromotionImageCommand("file-1", "bucket", "image/key.png", "image/png", 100L, now),
        new PromotionImageCommand("file-2", "bucket", "image/mobile.webp", "image/webp", 50L, now)), now);

    UpdateItemRequest request = captured.get();
    assertEquals("attribute_exists(#id) AND #status = :finalsPending", request.conditionExpression());
    assertTrue(request.updateExpression().contains("#previousStatus = #status"));
    assertTrue(request.updateExpression().contains("#status = :finalsRequesterPending"));
    assertEquals("FINALS_PENDING", request.expressionAttributeValues().get(":finalsPending").s());
    assertEquals("FINALS_REQUESTER_PENDING",
        request.expressionAttributeValues().get(":finalsRequesterPending").s());
    Map<String, software.amazon.awssdk.services.dynamodb.model.AttributeValue> imageRef =
        request.expressionAttributeValues().get(":imageRef").m();
    assertEquals("file-1", imageRef.get("fileId").s());
    assertEquals("bucket", imageRef.get("bucket").s());
    assertEquals("image/key.png", imageRef.get("key").s());
    assertEquals("image/png", imageRef.get("contentType").s());
    assertEquals("100", imageRef.get("size").n());
    assertEquals("PENDING", imageRef.get("status").s());
    var mobile = request.expressionAttributeValues().get(":mobileImageRef").m();
    assertEquals("file-2", mobile.get("fileId").s());
    assertEquals("image/mobile.webp", mobile.get("key").s());
    assertEquals("image/webp", mobile.get("contentType").s());
    assertEquals("50", mobile.get("size").n());
    assertTrue(!mobile.get("primary").bool());
    assertTrue(request.updateExpression().contains("#mobileImageRef = :mobileImageRef"));
  }
}
