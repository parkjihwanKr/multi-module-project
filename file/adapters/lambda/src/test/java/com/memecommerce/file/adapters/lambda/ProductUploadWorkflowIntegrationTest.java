package com.memecommerce.file.adapters.lambda;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.events.APIGatewayV2HTTPEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.file.app.FileApplicationServiceImplV1;
import com.memecommerce.file.app.converter.FileUploadWorkflowPayloadConverter;
import com.memecommerce.file.app.event.FileEventApplicationServiceImplV1;
import com.memecommerce.file.app.event.converter.FileOutboxWorkflowPayloadConverter;
import com.memecommerce.file.contract.event.FileOutboxQueueMessage;
import com.memecommerce.file.port.event.service.FileOutboxProcessorServiceV1;
import com.memecommerce.file.port.event.usecase.result.FileOutboxWorkflowResult;
import com.memecommerce.file.port.service.FileUploadWorkflowPortV1;
import com.memecommerce.file.port.service.PresignServiceV1;
import com.memecommerce.file.port.usecase.result.PresignResult;
import com.memecommerce.inventory.infra.export.repository.InventoryCommandOutboundAdapterV1;
import com.memecommerce.inventory.infra.export.service.InventoryCommandOutboundPortImplV1;
import com.memecommerce.inventory.infra.export.validator.InventoryOutboundValidator;
import com.memecommerce.product.infra.export.repository.ProductSnapshotDdbOutboundAdapterImplV1;
import com.memecommerce.product.infra.export.service.ProductCommandOutboundPortImplV1;
import com.memecommerce.product.infra.export.validator.ProductOutboundValidator;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

/** 실제 Handler/앱/변환기/저장 매퍼를 연결하며 AWS 호출만 대역으로 둔다. */
class ProductUploadWorkflowIntegrationTest {
  private final ObjectMapper json = new ObjectMapper();
  private final Clock clock = Clock.fixed(Instant.parse("2026-10-02T00:00:00Z"), ZoneOffset.UTC);
  private final PresignServiceV1 presign = mock(PresignServiceV1.class);
  private final FileUploadWorkflowPortV1 uploads = mock(FileUploadWorkflowPortV1.class);
  private final FileOutboxProcessorServiceV1 processor = mock(FileOutboxProcessorServiceV1.class);
  private final DynamoDbClient ddb = mock(DynamoDbClient.class);
  private final Context context = mock(Context.class);
  private final Map<String, Map<String, AttributeValue>> products = new HashMap<>();
  private final Map<String, Map<String, AttributeValue>> inventories = new LinkedHashMap<>();

  private UploadsPresignHandler handler() {
    when(context.getAwsRequestId()).thenReturn("request");
    when(presign.putPublicObject(anyString(), anyString(), anyLong(), any()))
        .thenAnswer(
            call ->
                PresignResult.of(
                    "https://upload.example/image",
                    call.getArgument(0),
                    Map.of("Content-Type", "image/png")));
    return new UploadsPresignHandler(
        new FileApplicationServiceImplV1(
            presign, uploads, new FileUploadWorkflowPayloadConverter(json)),
        json);
  }

  @Test void shoesPersistNumericOptionsAcrossPresignConsumerAndCatalogOutbox() throws Exception {
    verifyWorkflow("SHOES", List.of("BLACK", "WHITE"), List.of("230", "235", "300"),
        List.of(variant("BLACK", "230", 3), variant("WHITE", "235", 4), variant("WHITE", "300", 1)));
  }

  @Test void booksPersistOneDefaultInventoryWithoutFakeBlackMediumOptions() throws Exception {
    verifyWorkflow("BOOK", List.of("DEFAULT"), List.of("ONE_SIZE"), List.of(variant("DEFAULT", "ONE_SIZE", 7)));
  }

  @Test void measuredFurnitureSizesSurviveBothStages() throws Exception {
    verifyWorkflow("FURNITURE", List.of("BROWN"), List.of("DIMENSIONS_1200X600X750_MM"),
        List.of(variant("BROWN", "DIMENSIONS_1200X600X750_MM", 2)));
  }

  @Test void waistRingAndPaperCodesSurviveBothStages() throws Exception {
    // 각 실행은 독립적인 handler와 저장 대역을 사용한다.
    new ProductUploadWorkflowIntegrationTest().verifyWorkflow("BOTTOM", List.of("DEFAULT"), List.of("WAIST_28_IN"), List.of(variant("DEFAULT", "WAIST_28_IN", 2)));
    new ProductUploadWorkflowIntegrationTest().verifyWorkflow("ACCESSORY", List.of("DEFAULT"), List.of("RING_12"), List.of(variant("DEFAULT", "RING_12", 3)));
    new ProductUploadWorkflowIntegrationTest().verifyWorkflow("STATIONERY", List.of("DEFAULT"), List.of("A5"), List.of(variant("DEFAULT", "A5", 4)));
  }

  @Test void shoeClothingMismatchFailsBeforeUrlsOrOutboxAreCreated() throws Exception {
    var payload = workflow(List.of("BLACK"), List.of("M"), List.of(variant("BLACK", "M", 3)));
    payload.put("category", "SHOES");
    assertEquals(400, handler().handleRequest(event(payload), context).getStatusCode());
    verifyNoInteractions(presign, uploads, ddb);
  }

  @Test
  void manyColorsOneSizeTraversesSyncAndAsyncAndPersistsSeparateStocks() throws Exception {
    verifyWorkflow(
        List.of("BLACK", "WHITE"),
        List.of("M"),
        List.of(variant("BLACK", "M", 3), variant("WHITE", "M", 4)));
  }

  @Test
  void allColorsAndSizesPersistEveryVariantAcrossSyncAndAsyncStages() throws Exception {
    List<String> colors = List.of(
        "BLACK", "WHITE", "GRAY", "BEIGE", "BROWN", "NAVY", "BLUE",
        "RED", "PINK", "GREEN", "YELLOW", "ORANGE", "PURPLE");
    List<String> sizes = List.of("S", "M", "L", "XL", "XXL");
    List<Map<String, Object>> variants = colors.stream()
        .flatMap(color -> sizes.stream().map(size -> variant(color, size, 1)))
        .toList();

    assertEquals(65, variants.size());
    verifyWorkflow(colors, sizes, variants);
  }

  @Test
  void oneColorManySizesTraversesSyncAndAsyncAndPersistsSeparateStocks() throws Exception {
    verifyWorkflow(
        List.of("BLACK"),
        List.of("M", "L"),
        List.of(variant("BLACK", "M", 3), variant("BLACK", "L", 4)));
  }

  @Test
  void manyColorsAndScalarSizeAreNormalizedToListsAcrossBothStages() throws Exception {
    verifyWorkflow(
        List.of("BLACK", "WHITE"),
        "M",
        List.of(variant("BLACK", "M", 3), variant("WHITE", "M", 4)));
  }

  @Test
  void scalarColorAndManySizesAreNormalizedToListsAcrossBothStages() throws Exception {
    verifyWorkflow(
        "BLACK", List.of("M", "L"), List.of(variant("BLACK", "M", 3), variant("BLACK", "L", 4)));
  }

  @Test
  void missingClaimsDoesNotCreateUrlsOrOutbox() throws Exception {
    var event = event(workflow(List.of("BLACK"), List.of("M"), List.of(variant("BLACK", "M", 3))));
    event.setRequestContext(null);
    assertEquals(403, handler().handleRequest(event, context).getStatusCode());
    verifyNoInteractions(presign, uploads);
  }

  @Test
  void invalidFileMetadataFailsBeforeAnyOutboxIsWritten() throws Exception {
    var event = event(workflow(List.of("BLACK"), List.of("M"), List.of(variant("BLACK", "M", 3))));
    event.setBody(event.getBody().replace("\"size\":100", "\"size\":0"));
    assertEquals(400, handler().handleRequest(event, context).getStatusCode());
    verifyNoInteractions(presign, uploads);
  }

  @Test
  void presignFailureReturnsServerErrorAndDoesNotCreateWorkflow() throws Exception {
    var handler = handler();
    when(presign.putPublicObject(anyString(), anyString(), anyLong(), any()))
        .thenThrow(new IllegalStateException("S3 unavailable"));
    assertEquals(
        500,
        handler
            .handleRequest(
                event(workflow(List.of("BLACK"), List.of("M"), List.of(variant("BLACK", "M", 3)))),
                context)
            .getStatusCode());
    verifyNoInteractions(uploads);
  }

  private void verifyWorkflow(Object colors, Object sizes, List<Map<String, Object>> variants)
      throws Exception {
    verifyWorkflow("GOODS", colors, sizes, variants);
  }

  private void verifyWorkflow(String category, Object colors, Object sizes, List<Map<String, Object>> variants)
      throws Exception {
    var input = workflow(colors, sizes, variants);
    input.put("category", category);
    var response = handler().handleRequest(event(input), context);
    assertEquals(200, response.getStatusCode(), response.getBody());
    ArgumentCaptor<String> payload = ArgumentCaptor.forClass(String.class);
    ArgumentCaptor<String> outboxId = ArgumentCaptor.forClass(String.class);
    verify(uploads)
        .createWaitingForUpload(
            outboxId.capture(),
            eq("seller"),
            eq("PRODUCT_DRAFT_CREATE"),
            payload.capture(),
            anyList());
    var bound = json.readTree(payload.getValue());
    assertEquals(
        json.valueToTree(colors instanceof String ? List.of(colors) : colors), bound.path("color"));
    assertEquals(
        json.valueToTree(sizes instanceof String ? List.of(sizes) : sizes), bound.path("size"));
    assertTrue(bound.path("imageKeyList").get(0).asText().startsWith("public/"));
    assertTrue(response.getBody().contains(outboxId.getValue()));

    when(ddb.putItem(any(PutItemRequest.class)))
        .thenAnswer(
            call -> {
              PutItemRequest put = call.getArgument(0);
              inventories.put(put.item().get("id").s(), put.item());
              return PutItemResponse.builder().build();
            });
    when(ddb.transactWriteItems(any(TransactWriteItemsRequest.class)))
        .thenAnswer(
            call -> {
              TransactWriteItemsRequest tx = call.getArgument(0);
              for (var write : tx.transactItems())
                if (write.put() != null && "products".equals(write.put().tableName()))
                  products.put(write.put().item().get("id").s(), write.put().item());
              return TransactWriteItemsResponse.builder().build();
            });
    when(ddb.getItem(any(GetItemRequest.class)))
        .thenAnswer(
            call -> {
              GetItemRequest get = call.getArgument(0);
              return GetItemResponse.builder().item(products.get(get.key().get("id").s())).build();
            });
    when(processor.claimWorkflow(outboxId.getValue()))
        .thenReturn(
            Optional.of(
                FileOutboxWorkflowResult.builder()
                    .id(outboxId.getValue())
                    .userSub("seller")
                    .expectedObjectKeys(List.of(bound.path("imageKeyList").get(0).asText()))
                    .build()));
    var productPort =
        new ProductCommandOutboundPortImplV1(
            new ProductSnapshotDdbOutboundAdapterImplV1(
                ddb, "products", "inventory", "catalog-outbox", new ProductOutboundValidator()),
            clock);
    var inventoryPort =
        new InventoryCommandOutboundPortImplV1(
            clock,
            new InventoryCommandOutboundAdapterV1(
                ddb, "inventory", new InventoryOutboundValidator()));
    var service =
        new FileEventApplicationServiceImplV1(
            processor,
            new FileOutboxWorkflowPayloadConverter(json, clock),
            () -> productPort,
            () -> null,
            null,
            null,
            null,
            null,
            null,
            null,
            () -> inventoryPort);
    service.consumeFileOutbox(
        FileOutboxQueueMessage.of(
            outboxId.getValue(),
            null,
            "PRODUCT_DRAFT_CREATE",
            null,
            Map.of("workflowPayload", payload.getValue())));
    String id = bound.path("productId").asText();
    assertEquals(variants.size(), inventories.size());
    for (var variant : variants) {
      String key = id + "#" + variant.get("color") + "#" + variant.get("size");
      var stock = inventories.get(key);
      assertNotNull(stock, key);
      assertEquals(id, stock.get("productId").s());
      assertEquals(variant.get("quantity").toString(), stock.get("availableQty").n());
      assertEquals("0", stock.get("reservedQty").n());
    }
    assertEquals(
        bound.path("color"),
        json.valueToTree(
            products.get(id).get("color").l().stream().map(AttributeValue::s).toList()));
    assertEquals(
        bound.path("size"),
        json.valueToTree(
            products.get(id).get("size").l().stream().map(AttributeValue::s).toList()));
    var tx = ArgumentCaptor.forClass(TransactWriteItemsRequest.class);
    verify(ddb).transactWriteItems(tx.capture());
    var catalog =
        json.readTree(tx.getValue().transactItems().get(3).put().item().get("payload").s());
    assertEquals(bound.path("color"), catalog.path("color"));
    assertEquals(bound.path("size"), catalog.path("size"));
    assertEquals(category, catalog.path("category").asText());
    verify(processor).completeWorkflow(outboxId.getValue());
  }

  private Map<String, Object> workflow(
      Object colors, Object sizes, List<Map<String, Object>> variants) {
    var payload = new LinkedHashMap<String, Object>();
    payload.put("productId", "b6e4b55a-8d5d-4b18-9dcb-99ab9a0da3b0");
    payload.put("name", "상품");
    payload.put("price", "1000");
    payload.put("category", "GOODS");
    payload.put("color", colors);
    payload.put("size", sizes);
    payload.put("variants", variants);
    payload.put("saleStartAt", "2026-10-01T00:00:00Z");
    payload.put("saleEndAt", "2026-11-01T00:00:00Z");
    payload.put("tags", List.of("DAILY"));
    payload.put("searchable", true);
    payload.put("imageClientFileIds", List.of("image"));
    payload.put("certificateClientFileIds", List.of());
    payload.put("coverImageClientFileId", "image");
    payload.put("thumbnailClientFileId", "image");
    return payload;
  }

  private APIGatewayV2HTTPEvent event(Map<String, Object> payload) throws Exception {
    var event = new APIGatewayV2HTTPEvent();
    event.setBody(
        json.writeValueAsString(
            Map.of(
                "workflowType",
                "PRODUCT_DRAFT_CREATE",
                "workflowPayload",
                json.writeValueAsString(payload),
                "files",
                List.of(
                    Map.of(
                        "clientFileId",
                        "image",
                        "filename",
                        "image.png",
                        "mimeType",
                        "image/png",
                        "size",
                        100,
                        "type",
                        "product-image",
                        "productName",
                        "상품",
                        "productId",
                        "b6e4b55a-8d5d-4b18-9dcb-99ab9a0da3b0")))));
    var jwt = new APIGatewayV2HTTPEvent.RequestContext.Authorizer.JWT();
    jwt.setClaims(Map.of("sub", "seller", "pubId", "pub", "nickname", "owner"));
    var authorizer = new APIGatewayV2HTTPEvent.RequestContext.Authorizer();
    authorizer.setJwt(jwt);
    var requestContext = new APIGatewayV2HTTPEvent.RequestContext();
    requestContext.setAuthorizer(authorizer);
    event.setRequestContext(requestContext);
    return event;
  }

  private static Map<String, Object> variant(String color, String size, long quantity) {
    return Map.of("color", color, "size", size, "quantity", quantity);
  }
}
