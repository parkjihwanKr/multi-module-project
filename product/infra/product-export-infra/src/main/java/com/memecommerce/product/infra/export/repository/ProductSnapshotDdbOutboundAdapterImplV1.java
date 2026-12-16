package com.memecommerce.product.infra.export.repository;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.entity.ProductSummary;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.infra.ddb.mapper.ProductItemMapper;
import com.memecommerce.product.infra.ddb.schema.ProductDdbSchema;
import com.memecommerce.product.infra.ddb.support.ProductRepositorySupport;
import com.memecommerce.product.infra.export.constants.ProductDdbExpressions;
import com.memecommerce.product.infra.export.mapper.PatchProductItemMapper;
import com.memecommerce.product.infra.export.mapper.ProductDraftCreateDdbMapper;
import com.memecommerce.product.infra.export.mapper.ProductSummaryMapper;
import com.memecommerce.product.infra.export.validator.ProductOutboundValidator;
import com.memecommerce.product.port.export.snapshot.BurstProductSalesSnapshot;
import com.memecommerce.product.port.export.snapshot.ProductSalesSnapshot;
import com.memecommerce.product.port.export.usecase.command.CreateProductDraftCommand;
import com.memecommerce.product.port.export.usecase.command.PatchProductOwnerNicknameCommand;
import com.memecommerce.product.port.export.usecase.command.PatchProductStatusCommand;
import com.memecommerce.product.port.export.usecase.command.ProductVariantStockCommand;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;
import software.amazon.awssdk.services.dynamodb.model.Delete;
import software.amazon.awssdk.services.dynamodb.model.DescribeTableRequest;
import software.amazon.awssdk.services.dynamodb.model.DynamoDbException;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.ResourceNotFoundException;
import software.amazon.awssdk.services.dynamodb.model.ReturnValue;
import software.amazon.awssdk.services.dynamodb.model.ReturnValuesOnConditionCheckFailure;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;
import software.amazon.awssdk.services.dynamodb.model.Update;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

public class ProductSnapshotDdbOutboundAdapterImplV1 {
  public void synchronizeStockStatus(String productId, Instant now) {
    new ProductStockStatusDdbAdapter(
            dynamoDbClient, table, inventoryTable, commerceCatalogOutboxTable)
        .synchronize(productId, now);
  }

  private final DynamoDbClient dynamoDbClient;
  private final String table;
  private final String inventoryTable;
  private final String commerceCatalogOutboxTable;
  private final ProductOutboundValidator validator;

  public ProductSnapshotDdbOutboundAdapterImplV1(
      DynamoDbClient dynamoDbClient,
      String table,
      String inventoryTable,
      String commerceCatalogOutboxTable,
      ProductOutboundValidator validator) {
    this.dynamoDbClient = ProductRepositorySupport.requireDynamoDbClient(dynamoDbClient);
    this.table = ProductRepositorySupport.requireTable(table);
    this.inventoryTable = ProductRepositorySupport.requireTable(inventoryTable);
    this.commerceCatalogOutboxTable =
        ProductRepositorySupport.requireTable(commerceCatalogOutboxTable);
    this.validator = validator;
  }

  public BurstProductSalesSnapshot getBurstSalesSnapshot(String id) {
    validator.requireNonBlank("id", id);
    var item = dynamoDbClient.getItem(GetItemRequest.builder().tableName(table)
        .key(ProductRepositorySupport.pk(id)).consistentRead(true).build()).item();
    if (item.isEmpty()) throw new ProductCustomException(ProductExceptionCode.NOT_FOUND);
    Product product = ProductItemMapper.toDomain(item);
    return new BurstProductSalesSnapshot(
        ProductSalesSnapshot.of(product.getId(), product.getUserSub(),
            product.getName(), product.getDescription(), product.getPrice(), product.getStatus().getCode(),
            product.getSaleStartAt(), product.getSaleEndAt()), item.getOrDefault("campaignId", AttributeValue.fromS("")).s());
  }

  public Product createDraft(CreateProductDraftCommand command, Instant now) {
    // 1) export command 필수값 검증
    validateCreateDraft(command, now);

    try {
      // 2) 상품, 이름 예약, 카탈로그 outbox를 하나의 트랜잭션으로 저장
      dynamoDbClient.transactWriteItems(
          TransactWriteItemsRequest.builder()
              .transactItems(
                  TransactWriteItem.builder()
                      .put(ProductDraftCreateDdbMapper.productPut(table, command, now))
                      .build(),
                  TransactWriteItem.builder()
                      .put(ProductDraftCreateDdbMapper.uniqueNamePut(table, command, now))
                      .build(),
                  TransactWriteItem.builder()
                      .update(ProductDraftCreateDdbMapper.productSummaryUpdate(table, command, now))
                      .build(),
                  TransactWriteItem.builder()
                      .put(
                          ProductDraftCreateDdbMapper.commerceCatalogOutboxPut(
                              commerceCatalogOutboxTable, command, now))
                      .build())
              .build());
    } catch (TransactionCanceledException e) {
      // 3) at-least-once 재전달은 동일 상품 스냅샷 반환으로 멱등 처리
      if (command.getSourceOutboxId() != null) {
        var existing =
            dynamoDbClient
                .getItem(
                    GetItemRequest.builder()
                        .tableName(table)
                        .key(ProductRepositorySupport.pk(command.getId()))
                        .consistentRead(true)
                        .build())
                .item();
        if (!AttributeValue.fromS(command.getSourceOutboxId())
            .equals(existing.get("sourceOutboxId")))
          throw new ProductCustomException(ProductExceptionCode.PRODUCT_CONDITION_CHECK_FAILED);
      }
      return findById(command.getId())
          .orElseThrow(
              () ->
                  new ProductCustomException(ProductExceptionCode.PRODUCT_CONDITION_CHECK_FAILED));
    } catch (ResourceNotFoundException e) {
      throw new ProductCustomException(
          ProductExceptionCode.DDB_ERROR,
          ProductCustomException.operationFailed(
              "상품 초안 트랜잭션에서 찾을 수 없는 DynamoDB 테이블: " + missingDraftTables(), e));
    } catch (DynamoDbException e) {
      throw new ProductCustomException(ProductExceptionCode.DDB_ERROR, e);
    }

    // 4) 저장된 상품을 스냅샷으로 반환
    return findById(command.getId())
        .orElseThrow(() -> new ProductCustomException(ProductExceptionCode.NOT_FOUND));
  }

  private String missingDraftTables() {
    List<String> missing = new ArrayList<>();
    for (String tableName : List.of(table, inventoryTable, commerceCatalogOutboxTable)) {
      try {
        dynamoDbClient.describeTable(DescribeTableRequest.builder().tableName(tableName).build());
      } catch (ResourceNotFoundException ignored) {
        missing.add(tableName);
      } catch (DynamoDbException exception) {
        missing.add(tableName + " (조회 실패: " + exception.getClass().getSimpleName() + ")");
      }
    }
    return missing.isEmpty() ? "확인되지 않음" : String.join(", ", missing);
  }

  public List<String> deleteFailedFileDraft(
      String productId, String sourceOutboxId, Instant now) {
    validator.requireNonBlank("productId", productId);
    validator.requireNonBlank("sourceOutboxId", sourceOutboxId);
    var item =
        dynamoDbClient
            .getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(ProductRepositorySupport.pk(productId))
                    .consistentRead(true)
                    .build())
            .item();
    if (item == null || item.isEmpty()) return List.of();
    if (!AttributeValue.fromS(sourceOutboxId).equals(item.get("sourceOutboxId"))) {
      var protectedKeys = new LinkedHashSet<String>();
      for (String field :
          List.of(
              ProductDdbSchema.FIELD_COVER_IMAGE_KEY,
              ProductDdbSchema.FIELD_THUMBNAIL_PRODUCT_IMAGE_KEY)) {
        var value = item.get(field);
        if (value != null && value.s() != null && !value.s().isBlank())
          protectedKeys.add(value.s());
      }
      for (String field :
          List.of(
              ProductDdbSchema.FIELD_IMAGE_KEY_LIST, ProductDdbSchema.FIELD_CERTIFICATE_KEY_LIST)) {
        var value = item.get(field);
        if (value != null)
          for (var key : value.l())
            if (key.s() != null && !key.s().isBlank()) protectedKeys.add(key.s());
      }
      return List.copyOf(protectedKeys);
    }
    if (!AttributeValue.fromS("REVIEW_PENDING").equals(item.get("status")))
      throw ProductCustomException.operationFailed("검수 대기 초안만 실패 보상으로 삭제할 수 있습니다.");

    var writes = new ArrayList<TransactWriteItem>();
    writes.add(
        TransactWriteItem.builder()
            .delete(
                Delete.builder()
                    .tableName(table)
                    .key(ProductRepositorySupport.pk(productId))
                    .conditionExpression(
                        "sourceOutboxId = :source AND #status = :pending AND ver = :ver")
                    .expressionAttributeNames(Map.of("#status", "status"))
                    .expressionAttributeValues(
                        Map.of(
                            ":source",
                            AttributeValue.fromS(sourceOutboxId),
                            ":pending",
                            AttributeValue.fromS("REVIEW_PENDING"),
                            ":ver",
                            item.get("ver")))
                    .build())
            .build());
    String name =
        item.get("name").s().trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    writes.add(
        TransactWriteItem.builder()
            .delete(
                Delete.builder()
                    .tableName(table)
                    .key(
                        ProductRepositorySupport.pk(
                            ProductDdbSchema.UNIQUE_PRODUCT_NAME_PREFIX + name))
                    .conditionExpression("attribute_not_exists(id) OR productId = :product")
                    .expressionAttributeValues(Map.of(":product", AttributeValue.fromS(productId)))
                    .build())
            .build());
    writes.add(
        TransactWriteItem.builder()
            .update(
                Update.builder()
                    .tableName(table)
                    .key(ProductRepositorySupport.pk(ProductSummary.idOf(item.get("userSub").s())))
                    .updateExpression(
                        "SET updatedAt = :now ADD totalCount :minus, reviewPendingCount :minus")
                    .expressionAttributeValues(
                        Map.of(
                            ":now",
                            AttributeValue.fromN(Long.toString(now.toEpochMilli())),
                            ":minus",
                            AttributeValue.fromN("-1")))
                    .build())
            .build());
    if (item.get("draftCatalogOutboxId") != null) {
      writes.add(
          TransactWriteItem.builder()
              .delete(
                  Delete.builder()
                      .tableName(commerceCatalogOutboxTable)
                      .key(Map.of("id", item.get("draftCatalogOutboxId")))
                      .build())
              .build());
    }
    // 상품·이름 예약·집계·생성 이벤트를 함께 제거해 재시도 시 집계가 중복 감소하지 않는다.
    dynamoDbClient.transactWriteItems(
        TransactWriteItemsRequest.builder().transactItems(writes).build());
    return List.of();
  }

  public void validateCreateDraft(CreateProductDraftCommand command, Instant now) {
    validator.requireNonNull("command", command);
    validator.requireNonNull("now", now);
    validator.requireNonBlank("id", command.getId());
    validator.requireNonBlank("userSub", command.getUserSub());
    validator.requireNonBlank("ownerNickname", command.getOwnerNickname());
    validator.requireNonBlank("name", command.getName());
    validator.validateCategory(command.getCategory());
    validator.validateOptions(command.getCategory(), command.getColor(), command.getSize());
    validator.validateVariants(
        command.getVariants(), command.getColor(), command.getSize(), command.getQuantity());
    validator.requireNonNull("quantity", command.getQuantity());
    if (command.getVariants().isEmpty()
        || ProductVariantStockCommand.total(
                command.getVariants())
            != command.getQuantity())
      throw ProductCustomException.invalidArgument("상품 초안의 옵션 재고와 총수량이 일치해야 합니다.");
    validator.requireNonNull("price", command.getPrice());
    validator.requireNonNull("saleStartAt", command.getSaleStartAt());
    validator.requireNonNull("saleEndAt", command.getSaleEndAt());
    validator.requireNonBlank("commerceCatalogOutboxId", command.getCommerceCatalogOutboxId());
    validator.requireNonBlank("commerceCatalogEventType", command.getCommerceCatalogEventType());
    validator.requireNonBlank(
        "commerceCatalogPayloadJson", command.getCommerceCatalogPayloadJson());
    if (command.getQuantity() < 0L
        || command.getPrice().signum() < 0
        || !command.getSaleEndAt().isAfter(command.getSaleStartAt())) {
      throw new ProductCustomException(ProductExceptionCode.REQUIRED_FIELDS);
    }
  }

  public Optional<Product> findById(String productId) {
    // 1) 상품 id 검증
    validator.requireNonBlank("productId", productId);

    // 2) PK 기반 상품 단건 조회
    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                GetItemRequest.builder()
                    .tableName(table)
                    .key(ProductRepositorySupport.pk(productId))
                    .build())
            .item();

    // 3) 조회 결과가 없으면 Optional.empty 반환
    if (item == null || item.isEmpty()) return Optional.empty();

    // 4) DynamoDB item을 Product 도메인으로 변환
    return Optional.of(ProductItemMapper.toDomain(item));
  }

  public int getMyProductTotalCount(String sub) {
    return findSummaryBySub(sub).map(summary -> Math.max(summary.getTotalCount(), 0)).orElse(0);
  }

  private Optional<ProductSummary> findSummaryBySub(String sub) {
    validator.validateSub(sub);

    GetItemResponse response;
    try {
      response =
          dynamoDbClient.getItem(
              GetItemRequest.builder()
                  .tableName(table)
                  .key(ProductRepositorySupport.pk(ProductSummary.idOf(sub)))
                  .build());
    } catch (DynamoDbException ddbException) {
      throw new ProductCustomException(ProductExceptionCode.DDB_ERROR);
    }

    if (response.item() == null || response.item().isEmpty()) return Optional.empty();

    return Optional.ofNullable(ProductSummaryMapper.toDomain(response.item()));
  }

  public Product updateSoldOut(String id, Instant now) {
    // 1) 품절 변경 UpdateItem 요청 생성
    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(ProductRepositorySupport.pk(id))
            .updateExpression(ProductDdbExpressions.updateSetStatusWithTimestamps())
            .conditionExpression(ProductDdbExpressions.conditionAttributeExistsId())
            .expressionAttributeNames(statusAttributeNames())
            .expressionAttributeValues(statusAttributeValues(ProductStatus.SOLD_OUT, now))
            .returnValues(ReturnValue.ALL_NEW)
            .build();

    try {
      // 2) 품절 변경 후 최신 상품 반환
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return ProductItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      // 3) 상품 미존재 처리
      throw new ProductCustomException(ProductExceptionCode.NOT_FOUND);
    }
  }

  public Product patchOnSaleStatus(PatchProductStatusCommand command, Instant now) {
    if (ProductStatus.COMING_SOON.getCode().equals(command.getPreviousStatus())) {
      Product current =
          findById(command.getId())
              .orElseThrow(() -> new ProductCustomException(ProductExceptionCode.NOT_FOUND));
      // 판매 시작 후 재고 이벤트가 반영된 스케줄 재전달은 상태를 덮어쓰지 않는다.
      if (current.getStatus() == ProductStatus.TEMPORARILY_SOLD_OUT
          || current.getStatus() == ProductStatus.SOLD_OUT) return current;
    }
    return patchStatus(command, now);
  }

  public Product patchSaleEndedStatus(PatchProductStatusCommand command, Instant now) {
    Product current =
        findById(command.getId())
            .orElseThrow(() -> new ProductCustomException(ProductExceptionCode.NOT_FOUND));
    if (current.getStatus() == ProductStatus.SALE_ENDED) return current;
    if (current.getStatus() == ProductStatus.TEMPORARILY_SOLD_OUT
        || current.getStatus() == ProductStatus.SOLD_OUT) {
      command =
          PatchProductStatusCommand.of(
              command.getId(), current.getStatus().getCode(), command.getNextStatus());
    }
    return patchStatus(command, now);
  }

  public void patchOwnerNickname(PatchProductOwnerNicknameCommand command, Instant now) {
    validator.requireNonNull("command", command);
    validator.validateSub(command.getUserSub());
    validator.requireNonBlank("ownerNickname", command.getOwnerNickname());
    validator.requireNonNull("now", now);

    Map<String, AttributeValue> lastEvaluatedKey = null;
    do {
      QueryResponse page =
          dynamoDbClient.query(
              QueryRequest.builder()
                  .tableName(table)
                  .indexName("UserSubIndex")
                  .keyConditionExpression("#userSub = :userSub")
                  .expressionAttributeNames(Map.of("#userSub", ProductDdbSchema.FIELD_USER_SUB))
                  .expressionAttributeValues(
                      Map.of(":userSub", AttributeValue.fromS(command.getUserSub())))
                  .exclusiveStartKey(lastEvaluatedKey)
                  .build());

      for (Map<String, AttributeValue> item : page.items()) {
        AttributeValue id = item.get(ProductDdbSchema.FIELD_ID);
        if (id == null || id.s() == null || id.s().isBlank()) {
          continue;
        }
        updateOwnerNickname(id.s(), command.getOwnerNickname(), now);
      }
      lastEvaluatedKey = page.lastEvaluatedKey();
    } while (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty());
  }

  private void updateOwnerNickname(String productId, String ownerNickname, Instant now) {
    Map<String, String> names = new HashMap<>();
    names.put("#id", ProductDdbSchema.FIELD_ID);
    names.put("#ownerNickname", ProductDdbSchema.FIELD_OWNER_NICKNAME);
    names.put("#updatedAt", ProductDdbSchema.FIELD_UPDATED_AT);

    dynamoDbClient.updateItem(
        UpdateItemRequest.builder()
            .tableName(table)
            .key(ProductRepositorySupport.pk(productId))
            .conditionExpression("attribute_exists(#id)")
            .updateExpression("SET #ownerNickname = :ownerNickname, #updatedAt = :updatedAt")
            .expressionAttributeNames(names)
            .expressionAttributeValues(
                Map.of(
                    ":ownerNickname", AttributeValue.fromS(ownerNickname),
                    ":updatedAt", ProductItemMapper.instantEpochMillisAttr(now)))
            .build());
  }

  private Product patchStatus(PatchProductStatusCommand command, Instant now) {
    validator.requireNonBlank("id", command.getId());
    validator.requireNonBlank("previousStatus", command.getPreviousStatus());
    validator.requireNonBlank("nextStatus", command.getNextStatus());
    validator.requireNonNull("now", now);

    ProductStatus previousStatus = ProductStatus.from(command.getPreviousStatus());
    ProductStatus nextStatus = ProductStatus.from(command.getNextStatus());
    if (!previousStatus.canTransitTo(nextStatus)) {
      throw new ProductCustomException(ProductExceptionCode.NOT_ALLOW_UPDATE_STATUS);
    }

    UpdateItemRequest request =
        UpdateItemRequest.builder()
            .tableName(table)
            .key(ProductRepositorySupport.pk(command.getId()))
            .conditionExpression(
                ProductDdbExpressions.conditionAttributeExistsId()
                    + " AND "
                    + ProductDdbExpressions.nameOfProductField(ProductDdbSchema.FIELD_STATUS)
                    + " = "
                    + ProductDdbExpressions.valueExpectedStatus())
            .updateExpression(
                ProductDdbExpressions.updateSetStatusWithTimestamps()
                    + " ADD "
                    + ProductDdbExpressions.nameOfProductField(ProductDdbSchema.FIELD_VER)
                    + " "
                    + ProductDdbExpressions.valueOne())
            .expressionAttributeNames(onSaleStatusAttributeNames())
            .expressionAttributeValues(onSaleStatusAttributeValues(previousStatus, nextStatus, now))
            .returnValues(ReturnValue.ALL_NEW)
            .returnValuesOnConditionCheckFailure(ReturnValuesOnConditionCheckFailure.ALL_OLD)
            .build();

    try {
      UpdateItemResponse response = dynamoDbClient.updateItem(request);
      return ProductItemMapper.toDomain(response.attributes());
    } catch (ConditionalCheckFailedException e) {
      // SQS at-least-once 전달로 이미 목표 상태가 된 경우에는 멱등 성공으로 처리한다.
      if (isAlreadyAtStatus(e.item(), nextStatus)) {
        return ProductItemMapper.toDomain(e.item());
      }
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_CONDITION_CHECK_FAILED);
    } catch (DynamoDbException e) {
      throw new ProductCustomException(ProductExceptionCode.DDB_ERROR);
    }
  }

  private static boolean isAlreadyAtStatus(
      Map<String, AttributeValue> item, ProductStatus expectedStatus) {
    if (item == null || item.isEmpty()) {
      return false;
    }
    AttributeValue status = item.get(ProductDdbSchema.FIELD_STATUS);
    return status != null && expectedStatus.getCode().equals(status.s());
  }

  private Map<String, String> onSaleStatusAttributeNames() {
    return namesOf(
        ProductDdbSchema.FIELD_ID,
        ProductDdbSchema.FIELD_STATUS,
        ProductDdbSchema.FIELD_UPDATED_AT,
        ProductDdbSchema.FIELD_STATUS_CREATED_AT,
        ProductDdbSchema.FIELD_VER);
  }

  private Map<String, AttributeValue> onSaleStatusAttributeValues(
      ProductStatus previousStatus, ProductStatus nextStatus, Instant now) {
    Map<String, AttributeValue> values =
        new HashMap<>(statusAttributeValues(nextStatus, now));
    values.put(
        ProductDdbExpressions.valueExpectedStatus(),
        ProductItemMapper.stringAttr(previousStatus.getCode()));
    values.put(ProductDdbExpressions.valueOne(), AttributeValue.fromN("1"));
    return values;
  }

  private Map<String, String> statusAttributeNames() {
    return namesOf(
        ProductDdbSchema.FIELD_ID,
        ProductDdbSchema.FIELD_STATUS,
        ProductDdbSchema.FIELD_UPDATED_AT,
        ProductDdbSchema.FIELD_STATUS_CREATED_AT);
  }

  private Map<String, AttributeValue> statusAttributeValues(
      ProductStatus targetStatus, Instant now) {
    return Map.of(
        ProductDdbExpressions.valueStatus(),
        ProductItemMapper.stringAttr(targetStatus.getCode()),
        ProductDdbExpressions.valueUpdatedAt(),
        ProductItemMapper.instantEpochMillisAttr(now),
        ProductDdbExpressions.valueStatusCreatedAt(),
        ProductItemMapper.stringAttr(PatchProductItemMapper.getStatusCreatedAt(targetStatus, now)));
  }

  private static Map<String, String> namesOf(String... fields) {
    Set<String> targets = Set.of(fields);
    Map<String, String> names = new LinkedHashMap<>();
    for (Map.Entry<String, String> entry :
        ProductDdbExpressions.namesForProductFields().entrySet()) {
      if (targets.contains(entry.getValue())) {
        names.put(entry.getKey(), entry.getValue());
      }
    }
    return names;
  }
}
