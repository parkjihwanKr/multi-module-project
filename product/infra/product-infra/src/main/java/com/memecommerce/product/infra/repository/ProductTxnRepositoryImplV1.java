package com.memecommerce.product.infra.repository;

import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.infra.ddb.mapper.ProductItemMapper;
import com.memecommerce.product.infra.ddb.mapper.ProductOutboxPutMapper;
import com.memecommerce.product.infra.ddb.outbox.ProductOutbox;
import com.memecommerce.product.infra.ddb.schema.ProductDdbSchema;
import com.memecommerce.product.infra.ddb.support.ProductRepositorySupport;
import com.memecommerce.product.infra.mapper.ProductCommerceCatalogOutboxPutMapper;
import com.memecommerce.product.infra.mapper.ProductTxnRequestMapper;
import com.memecommerce.product.infra.validator.ProductValidator;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductTxnCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductTxnCommand;
import com.memecommerce.product.port.usecase.result.ApproveRejectProductTxnResult;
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
import software.amazon.awssdk.services.dynamodb.model.TransactionCanceledException;

public class ProductTxnRepositoryImplV1 {

  private final DynamoDbClient dynamoDb;
  private final String productTable;
  private final String productOutboxTable;
  private final String commerceCatalogOutboxTable;
  private final ProductValidator validator;

  public ProductTxnRepositoryImplV1(
      DynamoDbClient dynamoDb,
      String productTable,
      String productOutboxTable,
      String commerceCatalogOutboxTable,
      ProductValidator validator) {
    this.dynamoDb = ProductRepositorySupport.requireDynamoDbClient(dynamoDb);
    this.productTable = ProductRepositorySupport.requireTable(productTable);
    this.productOutboxTable = ProductRepositorySupport.requireTable(productOutboxTable);
    this.commerceCatalogOutboxTable =
        ProductRepositorySupport.requireTable(commerceCatalogOutboxTable);
    this.validator = Objects.requireNonNull(validator);
  }

  public ApproveRejectProductTxnResult approve(
      ApproveRejectProductTxnCommand command, Instant now) {
    return changeStatus(command, command.getNextStatus(), "APPROVED", now);
  }

  public ApproveRejectProductTxnResult reject(ApproveRejectProductTxnCommand command, Instant now) {
    return changeStatus(command, ProductStatus.REJECTED, "REJECTED", now);
  }

  public SoftDeleteProductTxnResult softDelete(
      SoftDeleteRestoreProductTxnCommand command, Instant now) {
    changeStatusAndDeletedAt(command, now);
    return softDeleteResultFromStoredItem(command, readProductItem(command.getId()));
  }

  public SoftDeleteProductTxnResult restore(
      SoftDeleteRestoreProductTxnCommand command, Instant now) {
    changeStatusAndDeletedAt(command, now);
    // 이전 상태가 현 상태로 무사히 변경되었다면, command의 PreviousStatus와 일치해야함.
    return softDeleteResultFromStoredItem(command, readProductItem(command.getId()));
  }

  private ApproveRejectProductTxnResult changeStatus(
      ApproveRejectProductTxnCommand command, ProductStatus status, String catalogEventType, Instant now) {
    // 1) Product 상태 변경 요청 검증
    validator.validateApproveRejectTxn(command, now);

    // 2) Commerce Catalog Outbox 식별자 생성

    // 3) Product 상태 변경과 Outbox 저장을 원자적으로 처리
    List<TransactWriteItem> items =
        new ArrayList<>(
            List.of(
                TransactWriteItem.builder()
                    .update(
                        ProductTxnRequestMapper.buildUpdateProductStatus(
                            productTable, command, status, now))
                    .build(),
                TransactWriteItem.builder()
                    .update(
                        ProductTxnRequestMapper.buildProductSummaryStatusTransitionUpdate(
                            productTable,
                            command.getOwnerSub(),
                            ProductStatus.REVIEW_PENDING,
                            status,
                            now))
                    .build(),
                TransactWriteItem.builder()
                    .put(
                        ProductOutboxPutMapper.buildPut(
                            productOutboxTable,
                            ProductOutbox.pending(
                                command.getProductOutboxId(),
                                command.getProductEventType(),
                                command.getId(),
                                command.getOwnerSub(),
                                command.getProductName(),
                                command.getOwnerNickname(),
                                now)))
                    .build()));

    items.add(
        TransactWriteItem.builder()
            .put(
                ProductCommerceCatalogOutboxPutMapper.buildPut(
                    commerceCatalogOutboxTable,
                    command.getCatalogOutboxId(),
                    command.getId(),
                    catalogEventType,
                    command.getCatalogPayloadToJson(),
                    now))
            .build());

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder().transactItems(items).build());
    } catch (TransactionCanceledException e) {
      throw new com.memecommerce.product.domain.exception.ProductCustomException(
          com.memecommerce.product.domain.exception.ProductExceptionCode
              .PRODUCT_CONDITION_CHECK_FAILED);
    }

    // 4) Product 상태 변경 결과 반환
    return approveRejectResultFromStoredItem(command.getId(), readProductItem(command.getId()));
  }

  private void changeStatusAndDeletedAt(SoftDeleteRestoreProductTxnCommand command, Instant now) {
    // 1) 상품 삭제·복원 트랜잭션 요청 검증
    validator.validateSoftDelete(command, now);

    // 2) 상품 상태 변경을 원자적으로 처리
    List<TransactWriteItem> items =
        new ArrayList<>(
            List.of(
                TransactWriteItem.builder()
                    .update(
                        ProductTxnRequestMapper.buildSoftDeleteRestoreProductUpdate(
                            productTable, command, now))
                    .build(),
                TransactWriteItem.builder()
                    .update(
                        ProductTxnRequestMapper.buildProductSummaryStatusTransitionUpdate(
                            productTable,
                            command.getUserSub(),
                            command.getExpectedStatus(),
                            command.getTargetStatus(),
                            now))
                    .build()));

    if (!ProductStatus.REVIEW_PENDING.equals(command.getExpectedStatus())) {
      items.add(
          TransactWriteItem.builder()
              .put(
                  ProductCommerceCatalogOutboxPutMapper.buildPut(
                      commerceCatalogOutboxTable,
                      command.getCatalogOutboxId(),
                      command.getId(),
                      command.isRestore() ? "RESTORED" : "DELETED",
                      command.getCatalogPayloadToJson(),
                      now))
              .build());
    }

    try {
      dynamoDb.transactWriteItems(TransactWriteItemsRequest.builder().transactItems(items).build());
    } catch (TransactionCanceledException e) {
      throw new com.memecommerce.product.domain.exception.ProductCustomException(
          com.memecommerce.product.domain.exception.ProductExceptionCode
              .PRODUCT_CONDITION_CHECK_FAILED);
    }
  }

  private Map<String, AttributeValue> readProductItem(String id) {
    return dynamoDb
        .getItem(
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
