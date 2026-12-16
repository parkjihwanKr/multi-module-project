package com.memecommerce.product.infra.crud.repository;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.infra.crud.mapper.ProductCommerceCatalogOutboxPutMapper;
import com.memecommerce.product.infra.crud.mapper.ProductCrudRequestMapper;
import com.memecommerce.product.infra.crud.validator.ProductCrudValidator;
import com.memecommerce.product.infra.ddb.mapper.ProductItemMapper;
import com.memecommerce.product.infra.ddb.mapper.ProductOutboxPutMapper;
import com.memecommerce.product.infra.ddb.outbox.ProductOutbox;
import com.memecommerce.product.infra.ddb.schema.ProductDdbSchema;
import com.memecommerce.product.infra.ddb.support.ProductRepositorySupport;
import com.memecommerce.product.port.crud.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.crud.usecase.command.PatchProductTagsTxnCommand;
import com.memecommerce.product.port.crud.usecase.command.PatchTxnCommand;
import com.memecommerce.product.port.crud.usecase.result.CreateTxnResult;
import com.memecommerce.product.port.crud.usecase.result.PatchTagTxnResult;
import com.memecommerce.product.port.crud.usecase.result.PatchTxnResult;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;

public class ProductCrudRepositoryV1 {
  private final String productTable;
  private final String productOutboxTable;
  private final String inventoryTable;
  private final String commerceCatalogOutboxTable;
  private final DynamoDbClient dynamoDbClient;
  private final ProductCrudValidator validator;

  public ProductCrudRepositoryV1(
      String productTable,
      String productOutboxTable,
      String inventoryTable,
      String commerceCatalogOutboxTable,
      DynamoDbClient dynamoDbClient,
      ProductCrudValidator validator) {
    this.productTable = productTable;
    this.productOutboxTable = productOutboxTable;
    this.inventoryTable = inventoryTable;
    this.commerceCatalogOutboxTable = commerceCatalogOutboxTable;
    this.dynamoDbClient = dynamoDbClient;
    this.validator = validator;
  }

  public Optional<Product> findById(String productId) {
    // 1) 상품 id 검증
    validator.requireNonBlank("productId", productId);

    // 2) PK 기반 상품 단건 조회
    Map<String, AttributeValue> item =
        dynamoDbClient
            .getItem(
                GetItemRequest.builder()
                    .tableName(productTable)
                    .key(ProductRepositorySupport.pk(productId))
                    .build())
            .item();

    // 3) 조회 결과가 없으면 Optional.empty 반환
    if (item == null || item.isEmpty()) return Optional.empty();

    // 4) DynamoDB item을 Product 도메인으로 변환
    return Optional.of(ProductItemMapper.toDomain(item));
  }

  public CreateTxnResult create(CreateTxnCommand cmd) {
    // 1) Product 생성 식별자와 상태 준비
    String productId = cmd.getId();
    ProductStatus status = cmd.getStatus();

    // 2) Outbox와 Product의 시간 불일치 문제를 해결하기 위한 목적으로써, app 모듈에서 시간 계산을 먼저 하고 옴.
    Instant now = cmd.getCreatedAt();

    // 3) Product 생성 요청 검증
    validator.validateCreateTxn(cmd, productId, now);

    if (cmd.getColor().size() != 1 || cmd.getSize().size() != 1)
      throw ProductCustomException.invalidArgument("여러 옵션의 상품 생성은 variants를 포함한 업로드 요청을 사용해야 합니다.");
    String inventoryId =
        com.memecommerce.common.types.ProductInventoryKey.of(
            productId, cmd.getColor().get(0).getCode(), cmd.getSize().get(0).getCode());

    // 4) Product 관련 table 모두 저장,
    // UpdateItemRequest는 조건식이 일치하지 않는 조건이라면, 해당 id를 부분 패치하는 것이 아닌, PutItemRequest의 성격을 가진다.
    // Product 초안과 catalog projection 생성 이벤트를 함께 보장한다.
    dynamoDbClient.transactWriteItems(
        TransactWriteItemsRequest.builder()
            .transactItems(
                TransactWriteItem.builder()
                    .put(
                        ProductCrudRequestMapper.buildCreateProductPut(
                            productTable, cmd, productId, now, status))
                    .build(),
                TransactWriteItem.builder()
                    .put(
                        ProductCrudRequestMapper.buildCreateInventoryPut(
                            inventoryTable, inventoryId, cmd.getQuantity(), now))
                    .build(),
                TransactWriteItem.builder()
                    .put(
                        ProductCrudRequestMapper.buildCreateUniqueNamePut(
                            productTable, productId, cmd.getName(), now))
                    .build(),
                TransactWriteItem.builder()
                    .update(
                        ProductCrudRequestMapper.buildCreateProductSummaryUpdate(
                            productTable, cmd, now))
                    .build(),
                TransactWriteItem.builder()
                    .put(
                        ProductOutboxPutMapper.buildPut(
                            productOutboxTable,
                            ProductOutbox.pending(
                                cmd.getProductOutboxId(),
                                cmd.getProductEventType(),
                                productId,
                                cmd.getUserSub(),
                                cmd.getName(),
                                cmd.getOwnerNickname(),
                                now)))
                    .build(),
                TransactWriteItem.builder()
                    .put(
                        ProductCommerceCatalogOutboxPutMapper.buildPut(
                            commerceCatalogOutboxTable,
                            cmd.getCommerceCatalogOutboxId(),
                            productId,
                            cmd.getCommerceCatalogEventType(),
                            cmd.getCommerceCatalogPayloadJson(),
                            now))
                    .build())
            .build());

    // 6) Product 생성 결과 반환
    return CreateTxnResult.of(
        productId,
        cmd.getName(),
        cmd.getDescription(),
        cmd.getPrice(),
        cmd.getStatus(),
        cmd.getCategory(),
        cmd.getColor(),
        cmd.getSize(),
        cmd.getOwnerNickname(),
        cmd.getCoverImageKey(),
        ProductCrudRequestMapper.safeList(cmd.getImageKeyList()),
        ProductCrudRequestMapper.safeList(cmd.getCertificateKeyList()),
        ProductCrudRequestMapper.safeList(cmd.getTags()),
        cmd.isCertVisibility(),
        now,
        cmd.getQuantity(),
        0L,
        cmd.getQuantity());
  }

  public PatchTxnResult patch(PatchTxnCommand cmd, Instant now) {
    // 1) Product 수정 요청 검증
    validator.validateUpdateTxn(cmd, now);

    // 2) Product 수정 요청 추가
    List<TransactWriteItem> txItems = new ArrayList<>();

    txItems.add(
        TransactWriteItem.builder()
            .update(ProductCrudRequestMapper.buildUpdateProduct(productTable, cmd, now))
            .build());

    txItems.add(
        TransactWriteItem.builder()
            .update(
                ProductCrudRequestMapper.buildProductSummaryStatusTransitionUpdate(
                    productTable, cmd.getUserSub(), cmd.getPreviousStatus(), cmd.getStatus(), now))
            .build());

    // 4) 수량 변경 시 Inventory 수정 요청 추가
    if (cmd.getQuantity() != null) {
      txItems.add(
          TransactWriteItem.builder()
              .update(ProductCrudRequestMapper.buildUpdateInventory(inventoryTable, cmd, now))
              .build());
    }

    // 5) 상품명이 변경된 경우 이름 유니크 레코드 교체
    String newNormalizedName = ProductCrudRequestMapper.normalizeName(cmd.getName());

    String previousNormalizedName = cmd.getPreviousNormalizedName();

    boolean nameChanged =
        previousNormalizedName != null && !previousNormalizedName.equals(newNormalizedName);

    if (nameChanged) {
      txItems.add(
          TransactWriteItem.builder()
              .put(
                  ProductCrudRequestMapper.buildCreateUniqueNamePut(
                      productTable, cmd.getId(), cmd.getName(), now))
              .build());

      txItems.add(
          TransactWriteItem.builder()
              .delete(
                  ProductCrudRequestMapper.buildDeleteUniqueName(
                      productTable, previousNormalizedName, cmd.getId()))
              .build());
    }

    // 6) Product 수정을 원자적으로 처리
    if (cmd.getProductOutboxId() != null) {
      txItems.add(
          TransactWriteItem.builder()
              .put(
                  ProductOutboxPutMapper.buildPut(
                      productOutboxTable,
                      ProductOutbox.pending(
                          cmd.getProductOutboxId(),
                          cmd.getProductEventType(),
                          cmd.getId(),
                          cmd.getUserSub(),
                          cmd.getName(),
                          cmd.getOwnerNickname(),
                          now)))
              .build());
    }

    txItems.add(
        TransactWriteItem.builder()
            .put(
                ProductCommerceCatalogOutboxPutMapper.buildPut(
                    commerceCatalogOutboxTable,
                    cmd.getCommerceCatalogOutboxId(),
                    cmd.getId(),
                    cmd.getCommerceCatalogEventType(),
                    cmd.getCommerceCatalogPayloadJson(),
                    now))
            .build());

    dynamoDbClient.transactWriteItems(
        TransactWriteItemsRequest.builder().transactItems(txItems).build());

    // 7) Product 수정 결과 반환
    return PatchTxnResult.of(
        cmd.getId(),
        cmd.getName(),
        cmd.getDescription(),
        cmd.getPrice(),
        cmd.getCategory(),
        cmd.getColor(),
        cmd.getSize(),
        cmd.getQuantity(),
        cmd.getOwnerNickname(),
        cmd.getCoverImageKey(),
        cmd.getThumbnailProductImageKey(),
        ProductCrudRequestMapper.safeList(cmd.getImageKeyList()),
        ProductCrudRequestMapper.safeList(cmd.getCertificateKeyList()),
        ProductCrudRequestMapper.safeList(cmd.getTags()),
        cmd.isCertVisibility(),
        cmd.getCreatedAt(),
        now);
  }

  public PatchTagTxnResult patchTags(PatchProductTagsTxnCommand command, Instant now) {
    // 1) 상품 태그 수정 트랜잭션 요청 검증
    validator.validatePatchTags(command, now);

    // 2) ProductSummary touch를 위한 소유자 조회
    String userSub =
        ProductItemMapper.stringValue(
            readProductItem(command.getId()), ProductDdbSchema.FIELD_USER_SUB);

    // 3) Product 태그 수정과 ProductSummary touch를
    // 하나의 DynamoDB 트랜잭션으로 처리
    dynamoDbClient.transactWriteItems(
        TransactWriteItemsRequest.builder()
            .transactItems(
                TransactWriteItem.builder()
                    .update(
                        ProductCrudRequestMapper.buildUpdateProductTag(productTable, command, now))
                    .build(),
                TransactWriteItem.builder()
                    .update(
                        ProductCrudRequestMapper.buildTouchProductSummaryUpdate(
                            productTable, userSub, now))
                    .build(),
                TransactWriteItem.builder()
                    .put(
                        ProductCommerceCatalogOutboxPutMapper.buildPut(
                            commerceCatalogOutboxTable,
                            command.getCommerceCatalogOutboxId(),
                            command.getId(),
                            "UPDATED",
                            command.getCommerceCatalogPayloadJson(),
                            now))
                    .build())
            .build());

    // 4) 태그 수정 결과 반환
    return PatchTagTxnResult.of(
        command.getId(), ProductCrudRequestMapper.safeList(command.getProductTags()), now);
  }

  private Map<String, AttributeValue> readProductItem(String id) {
    return dynamoDbClient
        .getItem(
            GetItemRequest.builder()
                .tableName(productTable)
                .key(Map.of(ProductDdbSchema.FIELD_ID, AttributeValue.fromS(id)))
                .consistentRead(true)
                .build())
        .item();
  }
}
