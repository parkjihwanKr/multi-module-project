package com.memecommerce.product.infra.repository;

import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.infra.ddb.schema.ProductDdbSchema;
import com.memecommerce.product.infra.ddb.support.ProductRepositorySupport;
import com.memecommerce.product.infra.mapper.CommerceCatalogOutboxPutMapper;
import com.memecommerce.product.infra.ddb.mapper.ProductItemMapper;
import com.memecommerce.product.infra.mapper.ProductTxnRequestMapper;
import com.memecommerce.product.infra.validator.ProductValidator;
import com.memecommerce.product.port.repository.ProductTxnRepositoryV1;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductTxnCommand;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.command.PatchProductTagsTxnCommand;
import com.memecommerce.product.port.usecase.command.PatchTxnCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductTxnCommand;
import com.memecommerce.product.port.usecase.result.ApproveRejectProductTxnResult;
import com.memecommerce.product.port.usecase.result.CreateTxnResult;
import com.memecommerce.product.port.usecase.result.PatchTagTxnResult;
import com.memecommerce.product.port.usecase.result.PatchTxnResult;
import com.memecommerce.product.port.usecase.result.SoftDeleteProductTxnResult;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;

public class ProductTxnRepositoryImplV1 implements ProductTxnRepositoryV1 {

  private final DynamoDbClient dynamoDb;
  private final String productTable;
  private final String inventoryTable;
  private final String commerceCatalogOutboxTable;
  private final ProductValidator validator;

  public ProductTxnRepositoryImplV1(
      DynamoDbClient dynamoDb, String productTable, String commerceCatalogOutboxTable,
      String inventoryTable, ProductValidator validator) {
    this.dynamoDb = ProductRepositorySupport.requireDynamoDbClient(dynamoDb);
    this.productTable = ProductRepositorySupport.requireTable(productTable);
    this.inventoryTable = ProductRepositorySupport.requireTable(inventoryTable);
    this.commerceCatalogOutboxTable
        = ProductRepositorySupport.requireTable(commerceCatalogOutboxTable);
    this.validator = Objects.requireNonNull(validator);
  }

  @Override
  public CreateTxnResult create(CreateTxnCommand cmd) {
    // 1) Product 생성 식별자와 상태 준비
    String productId = cmd.getId();
    ProductStatus status = cmd.getStatus();

    // 2) Outbox와 Product의 시간 불일치 문제를 해결하기 위한 목적으로써, app 모듈에서 시간 계산을 먼저 하고 옴.
    Instant now = cmd.getCreatedAt();

    // 3) Product 생성 요청 검증
    validator.validateCreateTxn(cmd, productId, now);

    // 4) Product 관련 table 모두 저장,
    //  UpdateItemRequest는 조건식이 일치하지 않는 조건이라면, 해당 id를 부분 패치하는 것이 아닌, PutItemRequest의 성격을 가진다.
    dynamoDb.transactWriteItems(
        TransactWriteItemsRequest.builder()
            .transactItems(
                TransactWriteItem.builder()
                    .put(ProductTxnRequestMapper.buildCreateProductPut(
                        productTable, cmd, productId, now, status)).build(),
                TransactWriteItem.builder()
                    .put(ProductTxnRequestMapper.buildCreateInventoryPut(
                        inventoryTable, productId, cmd.getQuantity(), now)).build(),
                TransactWriteItem.builder()
                    .put(ProductTxnRequestMapper.buildCreateUniqueNamePut(
                        productTable, productId, cmd.getName(), now)).build(),
                TransactWriteItem.builder()
                    .update(ProductTxnRequestMapper.buildCreateProductSummaryUpdate(
                        productTable, cmd, now)).build(),
                TransactWriteItem.builder()
                    .put(CommerceCatalogOutboxPutMapper.buildCreateProductOutboxPut(
                        commerceCatalogOutboxTable, cmd.getCatalogOutboxId(), productId, cmd.getCatalogPayload(), now)).build())
            .build()
    );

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
        ProductTxnRequestMapper.safeList(cmd.getImageKeyList()),
        ProductTxnRequestMapper.safeList(cmd.getCertificateKeyList()),
        ProductTxnRequestMapper.safeList(cmd.getTags()),
        cmd.isSearchable(),
        cmd.getSearchBoostScore(),
        cmd.isCertVisibility(),
        now,
        cmd.getQuantity(),
        0L,
        cmd.getQuantity()
    );
  }

  @Override
  public PatchTxnResult patch(PatchTxnCommand cmd, Instant now) {
    // 1) Product 수정 요청 검증
    validator.validateUpdateTxn(cmd, now);

    // 2) Commerce Catalog Outbox 식별자 생성
    String outboxId = cmd.getCatalogOutboxId();

    // 3) Product 수정 요청 추가
    List<TransactWriteItem> txItems = new ArrayList<>();

    txItems.add(
        TransactWriteItem.builder()
            .update(
                ProductTxnRequestMapper.buildUpdateProduct(
                    productTable,
                    cmd,
                    now))
            .build());

    txItems.add(
        TransactWriteItem.builder()
            .update(
                ProductTxnRequestMapper.buildProductSummaryStatusTransitionUpdate(
                    productTable,
                    cmd.getUserSub(),
                    cmd.getPreviousStatus(),
                    cmd.getStatus(),
                    now))
            .build());

    // 4) 수량 변경 시 Inventory 수정 요청 추가
    if (cmd.getQuantity() != null) {
      txItems.add(
          TransactWriteItem.builder()
              .update(
                  ProductTxnRequestMapper.buildUpdateInventory(
                      inventoryTable,
                      cmd,
                      now))
              .build());
    }

    // 5) 상품명이 변경된 경우 이름 유니크 레코드 교체
    String newNormalizedName =
        ProductTxnRequestMapper.normalizeName(cmd.getName());

    String previousNormalizedName =
        cmd.getPreviousNormalizedName();

    boolean nameChanged =
        previousNormalizedName != null
            && !previousNormalizedName.equals(newNormalizedName);

    if (nameChanged) {
      txItems.add(
          TransactWriteItem.builder()
              .put(
                  ProductTxnRequestMapper.buildCreateUniqueNamePut(
                      productTable,
                      cmd.getId(),
                      cmd.getName(),
                      now))
              .build());

      txItems.add(
          TransactWriteItem.builder()
              .delete(
                  ProductTxnRequestMapper.buildDeleteUniqueName(
                      productTable,
                      previousNormalizedName,
                      cmd.getId()))
              .build());
    }

    // 6) Commerce Catalog 반영을 위한 Outbox 저장 요청 추가
    txItems.add(
        TransactWriteItem.builder()
            .put(
                CommerceCatalogOutboxPutMapper
                    .buildPatchProductOutboxPut(
                        commerceCatalogOutboxTable,
                        outboxId,
                        cmd.getId(),
                        cmd.getCatalogPayloadToJson(),
                        now))
            .build());

    // 7) Product 수정과 Outbox 저장을 원자적으로 처리
    dynamoDb.transactWriteItems(
        TransactWriteItemsRequest.builder()
            .transactItems(txItems)
            .build());

    // 8) Product 수정 결과 반환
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
        ProductTxnRequestMapper.safeList(cmd.getImageKeyList()),
        ProductTxnRequestMapper.safeList(cmd.getCertificateKeyList()),
        ProductTxnRequestMapper.safeList(cmd.getTags()),
        cmd.isSearchable(),
        cmd.isCertVisibility(),
        cmd.getCreatedAt(),
        now);
  }

  @Override
  public ApproveRejectProductTxnResult approve(ApproveRejectProductTxnCommand command, Instant now) {
    return changeStatus(command, ProductStatus.ACTIVE, now);
  }

  @Override
  public ApproveRejectProductTxnResult reject(ApproveRejectProductTxnCommand command, Instant now) {
    return changeStatus(command, ProductStatus.REJECTED, now);
  }

  @Override
  public SoftDeleteProductTxnResult softDelete(
      SoftDeleteRestoreProductTxnCommand command, Instant now) {
    changeStatusAndDeletedAt(command, now);
    return softDeleteResultFromStoredItem(command, readProductItem(command.getId()));
  }

  @Override
  public SoftDeleteProductTxnResult restore(
      SoftDeleteRestoreProductTxnCommand command, Instant now) {
    changeStatusAndDeletedAt(command, now);
    // 이전 상태가 현 상태로 무사히 변경되었다면, command의 PreviousStatus와 일치해야함.
    return softDeleteResultFromStoredItem(command, readProductItem(command.getId()));
  }

  @Override
  public PatchTagTxnResult patchTags(
      PatchProductTagsTxnCommand command,
      Instant now
  ) {
    // 1) 상품 태그 수정 트랜잭션 요청 검증
    validator.validatePatchTags(command, now);

    // 2) Commerce Catalog Outbox 식별자 생성
    String outboxId = command.getCatalogOutboxId();
    String userSub = ProductItemMapper.stringValue(readProductItem(command.getId()), ProductDdbSchema.FIELD_USER_SUB);

    // 3) Product 태그 수정과 Commerce Catalog Outbox 저장을
    //    하나의 DynamoDB 트랜잭션으로 처리
    dynamoDb.transactWriteItems(
        TransactWriteItemsRequest.builder()
            .transactItems(
                TransactWriteItem.builder()
                    .update(
                        ProductTxnRequestMapper.buildUpdateProductTag(
                            productTable,
                            command,
                            now))
                    .build(),
                TransactWriteItem.builder()
                    .update(
                        ProductTxnRequestMapper.buildTouchProductSummaryUpdate(
                            productTable,
                            userSub,
                            now))
                    .build(),

                TransactWriteItem.builder()
                    .put(
                        CommerceCatalogOutboxPutMapper
                            .buildPatchProductOutboxPut(
                                commerceCatalogOutboxTable,
                                outboxId,
                                command.getId(),
                                command.getCatalogPayloadToJson(),
                                now))
                    .build())
            .build());

    // 4) 태그 수정 결과 반환
    return PatchTagTxnResult.of(
        command.getId(),
        ProductTxnRequestMapper.safeList(command.getProductTags()),
        now);
  }

  private ApproveRejectProductTxnResult changeStatus(
      ApproveRejectProductTxnCommand command, ProductStatus status, Instant now) {
    // 1) Product 상태 변경 요청 검증
    validator.validateApproveRejectTxn(command, now);

    // 2) Commerce Catalog Outbox 식별자 생성
    String outboxId = command.getCatalogOutboxId();

    // 3) Product 상태 변경과 Outbox 저장을 원자적으로 처리
    dynamoDb.transactWriteItems(
        TransactWriteItemsRequest.builder()
            .transactItems(
                TransactWriteItem.builder()
                    .update(
                        ProductTxnRequestMapper
                            .buildUpdateProductStatus(
                                productTable,
                                command,
                                status,
                                now))
                    .build(),
                TransactWriteItem.builder()
                    .update(
                        ProductTxnRequestMapper
                            .buildProductSummaryStatusTransitionUpdate(
                                productTable,
                                command.getSub(),
                                ProductStatus.REVIEW_PENDING,
                                status,
                                now))
                    .build(),
                TransactWriteItem.builder()
                    .put(
                        CommerceCatalogOutboxPutMapper
                            .buildPatchProductOutboxPut(
                                commerceCatalogOutboxTable,
                                outboxId,
                                command.getId(),
                                command.getCatalogPayloadToJson(),
                                now))
                    .build())
            .build());

    // 4) Product 상태 변경 결과 반환
    return approveRejectResultFromStoredItem(command.getId(), readProductItem(command.getId()));
  }

  private void changeStatusAndDeletedAt(
      SoftDeleteRestoreProductTxnCommand command, Instant now) {
    // 1) 상품 삭제·복원 트랜잭션 요청 검증
    validator.validateSoftDelete(command, now);

    // 2) Commerce Catalog Outbox 식별자 생성
    String outboxId = command.getCatalogOutboxId();

    // 3) 상품 상태 변경과 Commerce Catalog Outbox 저장을 원자적으로 처리
    dynamoDb.transactWriteItems(
        TransactWriteItemsRequest.builder()
            .transactItems(
                TransactWriteItem.builder()
                    .update(
                        ProductTxnRequestMapper
                            .buildSoftDeleteRestoreProductUpdate(
                                productTable,
                                command,
                                now))
                    .build(),
                TransactWriteItem.builder()
                    .update(
                        ProductTxnRequestMapper
                            .buildProductSummaryStatusTransitionUpdate(
                                productTable,
                                command.getUserSub(),
                                command.getExpectedStatus(),
                                command.getTargetStatus(),
                                now))
                    .build(),
                TransactWriteItem.builder()
                    .put(
                        CommerceCatalogOutboxPutMapper
                            .buildPatchProductOutboxPut(
                                commerceCatalogOutboxTable,
                                outboxId,
                                command.getId(),
                                command.getCatalogPayloadToJson(),
                                now))
                    .build())
            .build());
  }

  private Map<String, AttributeValue> readProductItem(String id) {
    return dynamoDb.getItem(
        GetItemRequest.builder()
            .tableName(productTable)
            .key(Map.of(ProductDdbSchema.FIELD_ID, AttributeValue.fromS(id)))
            .consistentRead(true)
            .build())
        .item();
  }

  private ApproveRejectProductTxnResult approveRejectResultFromStoredItem(
      String id, Map<String, AttributeValue> item) {
    return ApproveRejectProductTxnResult.of(
        id,
        ProductStatus.from(ProductItemMapper.stringValue(item, ProductDdbSchema.FIELD_STATUS)),
        ProductItemMapper.instantValue(item, ProductDdbSchema.FIELD_UPDATED_AT));
  }

  private SoftDeleteProductTxnResult softDeleteResultFromStoredItem(
      SoftDeleteRestoreProductTxnCommand command, Map<String, AttributeValue> item) {
    return SoftDeleteProductTxnResult.from(
        command,
        ProductStatus.from(ProductItemMapper.stringValue(item, ProductDdbSchema.FIELD_STATUS)));
  }
}
