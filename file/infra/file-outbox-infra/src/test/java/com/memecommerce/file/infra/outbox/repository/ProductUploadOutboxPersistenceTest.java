package com.memecommerce.file.infra.outbox.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;

class ProductUploadOutboxPersistenceTest {

  @Test
  void storesOptionArraysAndExpectedKeysWithPendingWorkflow() {
    var ddb = mock(DynamoDbClient.class);
    var repository = new FileOutboxRepositoryImplV1(ddb, "file-outbox");
    var payload = "{\"category\":\"SHOES\",\"color\":[\"BLACK\",\"WHITE\"],\"size\":[\"230\",\"235\"]}";
    repository.createWaitingForUpload(
        "intent",
        "seller",
        "PRODUCT_DRAFT_CREATE",
        payload,
        List.of("image/main", "image/thumbnail"));

    var request = ArgumentCaptor.forClass(PutItemRequest.class);
    verify(ddb).putItem(request.capture());
    var item = request.getValue().item();
    assertEquals("file-outbox", request.getValue().tableName());
    assertEquals("intent", item.get("id").s());
    assertEquals("PENDING", item.get("status").s());
    assertEquals("PRODUCT_DRAFT_CREATE", item.get("eventType").s());
    assertEquals(payload, item.get("workflowPayload").s());
    assertEquals(
        List.of("image/main", "image/thumbnail"),
        item.get("expectedObjectKeys").l().stream().map(value -> value.s()).toList());
    assertNotNull(request.getValue().conditionExpression());
  }

  @Test
  void preservesDefaultAndMeasuredOptionPayloadsWithoutRewritingCodes() {
    for (String size : List.of("ONE_SIZE", "RING_12", "DIMENSIONS_1200X600X750_MM")) {
      var ddb = mock(DynamoDbClient.class);
      var repository = new FileOutboxRepositoryImplV1(ddb, "file-outbox");
      var payload = "{\"color\":[\"DEFAULT\"],\"size\":[\"" + size + "\"],\"variants\":[{\"color\":\"DEFAULT\",\"size\":\"" + size + "\",\"quantity\":3}]}";
      repository.createWaitingForUpload("intent", "seller", "PRODUCT_DRAFT_CREATE", payload, List.of("image/main"));
      var request = ArgumentCaptor.forClass(PutItemRequest.class);
      verify(ddb).putItem(request.capture());
      assertEquals(payload, request.getValue().item().get("workflowPayload").s());
    }
  }

  @Test
  void duplicateIntentDoesNotOverwriteExistingOutbox() {
    var ddb = mock(DynamoDbClient.class);
    when(ddb.putItem(any(PutItemRequest.class)))
        .thenThrow(ConditionalCheckFailedException.builder().message("already exists").build());
    var repository = new FileOutboxRepositoryImplV1(ddb, "file-outbox");
    assertDoesNotThrow(
        () ->
            repository.createWaitingForUpload(
                "intent", "seller", "PRODUCT_DRAFT_CREATE", "{}", List.of("image/main")));
    verify(ddb, never())
        .updateItem(any(software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest.class));
  }
}
