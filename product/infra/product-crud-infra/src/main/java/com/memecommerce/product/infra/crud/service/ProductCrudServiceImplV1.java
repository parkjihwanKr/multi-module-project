package com.memecommerce.product.infra.crud.service;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.infra.crud.repository.ProductCrudRepositoryV1;
import com.memecommerce.product.port.crud.service.ProductCrudServiceV1;
import com.memecommerce.product.port.crud.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.crud.usecase.command.PatchProductTagsTxnCommand;
import com.memecommerce.product.port.crud.usecase.command.PatchTxnCommand;
import com.memecommerce.product.port.crud.usecase.result.CreateTxnResult;
import com.memecommerce.product.port.crud.usecase.result.PatchTagTxnResult;
import com.memecommerce.product.port.crud.usecase.result.PatchTxnResult;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductCrudServiceImplV1 implements ProductCrudServiceV1 {
  private final Clock clock;
  private final ProductCrudRepositoryV1 repository;

  @Override
  public Product existAndValidById(String productId, String ownerSub) {
    Product product =
        repository
            .findById(productId)
            .orElseThrow(() -> new ProductCustomException(ProductExceptionCode.NOT_FOUND));
    if (product.getUserSub().equals(ownerSub)) return product;
    throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_OWNER);
  }

  @Override
  public CreateTxnResult create(CreateTxnCommand txnCommand) {
    return repository.create(txnCommand);
  }

  @Override
  public PatchTxnResult patch(PatchTxnCommand txnCommand) {
    return repository.patch(txnCommand, getNow());
  }

  @Override
  public PatchTagTxnResult patchTag(PatchProductTagsTxnCommand command) {
    return repository.patchTags(command, getNow());
  }

  private Instant getNow() {
    return Instant.now(clock);
  }
}
