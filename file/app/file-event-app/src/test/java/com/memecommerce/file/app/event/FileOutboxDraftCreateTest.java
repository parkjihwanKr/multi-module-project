package com.memecommerce.file.app.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.emoji.domain.factory.EmojiFactory;
import com.memecommerce.emoji.infra.export.service.EmojiCommandOutboundPortImplV1;
import com.memecommerce.emoji.infra.repository.EmojiTxnRepositoryImplV1;
import com.memecommerce.emoji.infra.service.EmojiTxnServiceImplV1;
import com.memecommerce.emoji.infra.validator.EmojiValidator;
import com.memecommerce.emoji.port.export.service.EmojiCommandOutboundPortV1;
import com.memecommerce.file.app.event.converter.FileOutboxWorkflowPayloadConverter;
import com.memecommerce.file.contract.event.FileOutboxQueueMessage;
import com.memecommerce.file.port.event.service.EmojiFileEventServiceV1;
import com.memecommerce.file.port.event.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.port.event.usecase.command.CreateEmojiFileEventCommand;
import com.memecommerce.file.port.event.usecase.command.CreateProductDraftFilesEventCommand;
import com.memecommerce.file.port.event.usecase.command.EmojiFileCleanupEventCommand;
import com.memecommerce.file.port.event.usecase.result.FileOutboxWorkflowResult;
import com.memecommerce.notification.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.product.infra.export.repository.ProductSnapshotDdbOutboundAdapterImplV1;
import com.memecommerce.product.infra.export.service.ProductCommandOutboundPortImplV1;
import com.memecommerce.product.infra.export.validator.ProductOutboundValidator;
import com.memecommerce.product.port.export.service.ProductCommandOutboundPortV1;
import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsResponse;

class FileOutboxDraftCreateTest {
  private static final String USER_SUB = "user-sub";
  private static final List<
          com.memecommerce.inventory.port.export.usecase.command.CreateInventoryCommand>
      INVENTORY_CREATES = new java.util.ArrayList<>();
  private static final ObjectMapper JSON = new ObjectMapper();

  @Test
  void productDraftOutboxCreatesVariantInventoryThroughPortBeforeProductTransaction()
      throws Exception {
    AtomicReference<TransactWriteItemsRequest> writes = new AtomicReference<>();
    DynamoDbClient dynamoDb = dynamoDb(writes, true);
    ProductCommandOutboundPortV1 productPort =
        new ProductCommandOutboundPortImplV1(
            new ProductSnapshotDdbOutboundAdapterImplV1(
                dynamoDb,
                "products",
                "inventory",
                "catalog-outbox",
                new ProductOutboundValidator()),
            fixedClock());
    AtomicReference<CreateProductDraftFilesEventCommand> files = new AtomicReference<>();
    AtomicBoolean checkedUploads = new AtomicBoolean();
    AtomicBoolean completed = new AtomicBoolean();
    FileEventApplicationServiceImplV1 service =
        service(processor(checkedUploads, completed, files), productPort, null, null);

    INVENTORY_CREATES.clear();
    Map<String, Object> workflow =
        Map.ofEntries(
            Map.entry("productId", "product-1"),
            Map.entry("userSub", USER_SUB),
            Map.entry("pubId", "pub-1"),
            Map.entry("nickname", "owner"),
            Map.entry("name", "product"),
            Map.entry("price", "100"),
            Map.entry("quantity", 10),
            Map.entry("category", "GOODS"),
            Map.entry(
                "variants",
                List.of(
                    Map.of("color", "BLACK", "size", "M", "quantity", 3),
                    Map.of("color", "BLACK", "size", "L", "quantity", 4),
                    Map.of("color", "WHITE", "size", "S", "quantity", 3))),
            Map.entry("tags", List.of("DAILY")),
            Map.entry("color", List.of("BLACK", "WHITE")),
            Map.entry("size", List.of("S", "M", "L")),
            Map.entry("saleStartAt", "2026-09-29T00:00:00Z"),
            Map.entry("saleEndAt", "2026-10-10T23:59:59Z"),
            Map.entry("searchable", true),
            Map.entry("imageKeyList", List.of("public/product.png")),
            Map.entry("certificateKeyList", List.of()));

    service.consumeFileOutbox(message("PRODUCT_DRAFT_CREATE", workflow));

    assertTrue(checkedUploads.get());
    assertNotNull(files.get());
    assertEquals("public/product.png", files.get().files().get(0).key());
    assertNotNull(writes.get());
    assertEquals("products", writes.get().transactItems().get(0).put().tableName());
    assertEquals("product-1", writes.get().transactItems().get(0).put().item().get("id").s());
    Map<String, software.amazon.awssdk.services.dynamodb.model.AttributeValue> productItem =
        writes.get().transactItems().get(0).put().item();
    org.junit.jupiter.api.Assertions.assertFalse(productItem.containsKey("searchable"));
    org.junit.jupiter.api.Assertions.assertFalse(productItem.containsKey("searchBoostScore"));
    assertEquals(
        List.of("BLACK", "WHITE"),
        productItem.get("color").l().stream().map(value -> value.s()).toList());
    assertEquals(
        List.of("S", "M", "L"),
        productItem.get("size").l().stream().map(value -> value.s()).toList());
    assertEquals(
        List.of("product-1#BLACK#M", "product-1#BLACK#L", "product-1#WHITE#S"),
        INVENTORY_CREATES.stream().map(value -> value.getInventoryId()).toList());
    assertEquals(
        List.of(3L, 4L, 3L), INVENTORY_CREATES.stream().map(value -> value.getQuantity()).toList());
    assertEquals(4, writes.get().transactItems().size());
    assertEquals("catalog-outbox", writes.get().transactItems().get(3).put().tableName());
    com.fasterxml.jackson.databind.JsonNode catalogPayload =
        JSON.readTree(writes.get().transactItems().get(3).put().item().get("payload").s());
    org.junit.jupiter.api.Assertions.assertFalse(catalogPayload.has("searchable"));
    org.junit.jupiter.api.Assertions.assertFalse(catalogPayload.has("searchBoostScore"));
    assertEquals(JSON.valueToTree(List.of("BLACK", "WHITE")), catalogPayload.path("color"));
    assertEquals(JSON.valueToTree(List.of("S", "M", "L")), catalogPayload.path("size"));
    assertTrue(completed.get());
  }

  @Test
  void emojiDraftOutboxWritesEmojiInOneTransaction() throws Exception {
    AtomicReference<TransactWriteItemsRequest> writes = new AtomicReference<>();
    DynamoDbClient dynamoDb = dynamoDb(writes, false);
    EmojiCommandOutboundPortV1 emojiPort =
        new EmojiCommandOutboundPortImplV1(
            null,
            fixedClock(),
            new EmojiTxnServiceImplV1(
                fixedClock(),
                new EmojiFactory(),
                new EmojiTxnRepositoryImplV1(
                    "emojis", "catalog-outbox", dynamoDb, new EmojiValidator())));
    AtomicReference<CreateEmojiFileEventCommand> files = new AtomicReference<>();
    AtomicBoolean checkedUploads = new AtomicBoolean();
    AtomicBoolean completed = new AtomicBoolean();
    EmojiFileEventServiceV1 emojiFiles =
        proxy(
            EmojiFileEventServiceV1.class,
            (method, args) -> {
              if ("createWithCleanupHandle".equals(method)) {
                CreateEmojiFileEventCommand request = (CreateEmojiFileEventCommand) args[0];
                files.set(request);
                return new EmojiFileCleanupEventCommand(
                    USER_SUB,
                    List.of(USER_SUB, USER_SUB),
                    List.of("file-1", "file-2"),
                    List.of(
                        new EmojiFileCleanupEventCommand.Snapshot(
                            "file-1", "public/cover.png", "image/png", 100L),
                        new EmojiFileCleanupEventCommand.Snapshot(
                            "file-2", "public/emoji.png", "image/png", 200L)));
              }
              throw new AssertionError(method);
            });
    FileEventApplicationServiceImplV1 service =
        service(
            processor(checkedUploads, completed, new AtomicReference<>()),
            null,
            emojiFiles,
            emojiPort);
    Map<String, Object> cover =
        Map.of(
            "fileKey",
            "public/cover.png",
            "mimeType",
            "image/png",
            "size",
            100,
            "originalFilename",
            "cover.png",
            "isPrimary",
            true);
    Map<String, Object> image =
        Map.of(
            "fileKey",
            "public/emoji.png",
            "mimeType",
            "image/png",
            "size",
            200,
            "originalFilename",
            "emoji.png",
            "isPrimary",
            false);
    Map<String, Object> workflow =
        Map.ofEntries(
            Map.entry("userSub", USER_SUB),
            Map.entry("pubId", "pub-1"),
            Map.entry("nickname", "owner"),
            Map.entry("name", "emoji"),
            Map.entry("description", "description"),
            Map.entry("isDerivative", true),
            Map.entry("price", "100"),
            Map.entry("searchable", true),
            Map.entry("tags", List.of("DAILY")),
            Map.entry("saleStartAt", "2026-09-29T00:00:00Z"),
            Map.entry("saleEndAt", "2026-10-10T23:59:59Z"),
            Map.entry("coverImage", cover),
            Map.entry("images", List.of(image)));

    service.consumeFileOutbox(message("EMOJI_DRAFT_CREATE", workflow));

    assertTrue(checkedUploads.get());
    assertEquals(2, files.get().fileRequests().size());
    assertNotNull(writes.get());
    assertEquals("emojis", writes.get().transactItems().get(0).put().tableName());
    assertEquals("catalog-outbox", writes.get().transactItems().get(1).put().tableName());
    assertTrue(completed.get());
  }

  private static FileEventApplicationServiceImplV1 service(
      FileOutboxProcessorServiceV1 processor,
      ProductCommandOutboundPortV1 productPort,
      EmojiFileEventServiceV1 emojiFiles,
      EmojiCommandOutboundPortV1 emojiPort) {
    NotificationCommandOutboundPortV1 notifications =
        proxy(NotificationCommandOutboundPortV1.class, (method, args) -> null);
    return new FileEventApplicationServiceImplV1(
        processor,
        new FileOutboxWorkflowPayloadConverter(JSON, Clock.systemUTC()),
        () -> productPort,
        () -> notifications,
        null,
        () -> emojiPort,
        () -> emojiFiles,
        null,
        null,
        null,
        () ->
            proxy(
                com.memecommerce.inventory.port.export.service.InventoryCommandOutboundPortV1.class,
                (method, args) -> {
                  if (!"create".equals(method)) throw new AssertionError(method);
                  INVENTORY_CREATES.add(
                      (com.memecommerce.inventory.port.export.usecase.command
                              .CreateInventoryCommand)
                          args[0]);
                  return null;
                }));
  }

  private static FileOutboxProcessorServiceV1 processor(
      AtomicBoolean checkedUploads,
      AtomicBoolean completed,
      AtomicReference<CreateProductDraftFilesEventCommand> files) {
    return proxy(
        FileOutboxProcessorServiceV1.class,
        (method, args) -> {
          switch (method) {
            case "claimWorkflow":
              return Optional.of(
                  FileOutboxWorkflowResult.builder()
                      .id((String) args[0])
                      .userSub(USER_SUB)
                      .expectedObjectKeys(List.of())
                      .build());
            case "requireExpectedObjectsUploaded":
              checkedUploads.set(true);
              return null;
            case "createProductDraftFiles":
              files.set((CreateProductDraftFilesEventCommand) args[0]);
              return null;
            case "completeWorkflow":
              completed.set(true);
              return null;
            default:
              throw new AssertionError(method);
          }
        });
  }

  private static Clock fixedClock() {
    return Clock.fixed(Instant.parse("2026-09-29T00:00:00Z"), ZoneOffset.UTC);
  }

  private static DynamoDbClient dynamoDb(
      AtomicReference<TransactWriteItemsRequest> writes, boolean readProduct) {
    return proxy(
        DynamoDbClient.class,
        (method, args) -> {
          if ("transactWriteItems".equals(method)) {
            writes.set((TransactWriteItemsRequest) args[0]);
            return TransactWriteItemsResponse.builder().build();
          }
          if ("getItem".equals(method) && readProduct) {
            return GetItemResponse.builder()
                .item(writes.get().transactItems().get(0).put().item())
                .build();
          }
          if ("serviceName".equals(method)) return "DynamoDb";
          throw new AssertionError(method);
        });
  }

  private static FileOutboxQueueMessage message(String eventType, Map<String, Object> workflow)
      throws Exception {
    return FileOutboxQueueMessage.of(
        "outbox-1",
        null,
        eventType,
        null,
        Map.of("workflowPayload", JSON.writeValueAsString(workflow)));
  }

  private interface Invocation {
    Object invoke(String method, Object[] args);
  }

  private static <T> T proxy(Class<T> type, Invocation invocation) {
    return type.cast(
        Proxy.newProxyInstance(
            type.getClassLoader(),
            new Class<?>[] {type},
            (proxy, method, args) -> invocation.invoke(method.getName(), args)));
  }
}
