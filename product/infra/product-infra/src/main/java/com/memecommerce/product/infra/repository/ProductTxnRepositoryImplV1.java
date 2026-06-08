package com.memecommerce.product.infra.repository;

import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.infra.mapper.ProductTxnRequestMapper;
import com.memecommerce.product.infra.validator.ProductValidator;
import com.memecommerce.product.port.repository.ProductTxnRepositoryV1;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.command.UpdateTxnCommand;
import com.memecommerce.product.port.usecase.result.CreateTxnResult;
import com.memecommerce.product.port.usecase.result.UpdateTxnResult;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItem;
import software.amazon.awssdk.services.dynamodb.model.TransactWriteItemsRequest;

public class ProductTxnRepositoryImplV1 implements ProductTxnRepositoryV1 {

  private final DynamoDbClient dynamoDb;
  private final String productTable;
  private final String inventoryTable;
  private final ProductValidator validator;

  public ProductTxnRepositoryImplV1(
      DynamoDbClient dynamoDb, String productTable,
      String inventoryTable, ProductValidator validator) {
    this.dynamoDb = ProductRepositorySupport.requireDynamoDbClient(dynamoDb);
    this.productTable = ProductRepositorySupport.requireTable(productTable);
    this.inventoryTable = ProductRepositorySupport.requireTable(inventoryTable);
    this.validator = Objects.requireNonNull(validator);
  }

  @Override
  public CreateTxnResult create(CreateTxnCommand cmd, Instant now) {
    String productId = generateId();
    ProductStatus status = ProductStatus.REVIEW_PENDING;
    validator.validateCreateTxn(cmd, productId, now);

    dynamoDb.transactWriteItems(
        TransactWriteItemsRequest.builder()
            .transactItems(
                TransactWriteItem.builder().put(
                    ProductTxnRequestMapper.buildCreateProductPut(
                        productTable, cmd, productId, now, status)).build(),
                TransactWriteItem.builder().put(
                    ProductTxnRequestMapper.buildCreateInventoryPut(
                        inventoryTable, productId, cmd.getQuantity(), now)).build(),
                TransactWriteItem.builder().put(
                    ProductTxnRequestMapper.buildCreateUniqueNamePut(
                        productTable, productId, cmd.getName(), now)).build())
            .build());

    return CreateTxnResult.of(
        productId,
        cmd.getName(),
        cmd.getDescription(),
        cmd.getPrice(),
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
        cmd.getQuantity());
  }

  @Override
  public UpdateTxnResult update(UpdateTxnCommand cmd, Instant now) {
    validator.validateUpdateTxn(cmd, now);

    List<TransactWriteItem> txItems = new ArrayList<>();
    txItems.add(
        TransactWriteItem.builder()
            .update(ProductTxnRequestMapper.buildUpdateProduct(productTable, cmd, now))
            .build());

    if (cmd.getQuantity() != null) {
      txItems.add(
          TransactWriteItem.builder()
              .update(ProductTxnRequestMapper.buildUpdateInventory(inventoryTable, cmd, now))
              .build());
    }

    String newNorm = ProductTxnRequestMapper.normalizeName(cmd.getName());
    String prevNorm = cmd.getPreviousNormalizedName();
    boolean nameChanged = prevNorm != null && !prevNorm.equals(newNorm);

    if (nameChanged) {
      txItems.add(
          TransactWriteItem.builder()
              .put(ProductTxnRequestMapper.buildCreateUniqueNamePut(
                  productTable, cmd.getId(), cmd.getName(), now))
              .build());
      txItems.add(
          TransactWriteItem.builder()
              .delete(ProductTxnRequestMapper.buildDeleteUniqueName(
                  productTable, prevNorm, cmd.getId()))
              .build());
    }

    dynamoDb.transactWriteItems(
        TransactWriteItemsRequest.builder()
            .transactItems(txItems)
            .build());

    return UpdateTxnResult.of(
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
        cmd.getCreatedAt());
  }

  private String generateId(){
    return UUID.randomUUID().toString();
  }
}
