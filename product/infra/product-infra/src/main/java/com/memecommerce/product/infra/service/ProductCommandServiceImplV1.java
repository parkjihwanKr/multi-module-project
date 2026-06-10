package com.memecommerce.product.infra.service;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.factory.ProductFactoryV2;
import com.memecommerce.product.port.repository.ProductAtomicRepositoryV1;
import com.memecommerce.product.port.repository.ProductTxnRepositoryV1;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductCommand;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.command.PatchProductTagsCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductCommand;
import com.memecommerce.product.port.usecase.command.PatchTxnCommand;
import com.memecommerce.product.port.usecase.result.ApproveRejectProductTxnResult;
import com.memecommerce.product.port.usecase.result.CreateTxnResult;
import com.memecommerce.product.port.usecase.result.PatchTxnResult;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductCommandServiceImplV1 implements ProductCommandServiceV1 {

  private final Clock clock;
  private final ProductFactoryV2 factory;
  private final ProductAtomicRepositoryV1 productAtomicRepository;
  private final ProductTxnRepositoryV1 productTxnRepository;

  @Override
  public ApproveRejectProductTxnResult approve(ApproveRejectProductCommand command) {
    return productTxnRepository.approve(command, getNow());
  }

  @Override
  public ApproveRejectProductTxnResult reject(ApproveRejectProductCommand command) {
    return productTxnRepository.reject(command, getNow());
  }
  @Override
  public Product softDelete(SoftDeleteRestoreProductCommand command) {
    return productAtomicRepository.softDelete(command, getNow());
  }

  @Override
  public Product restore(SoftDeleteRestoreProductCommand command) {
    return productAtomicRepository.restore(command, getNow());
  }

  @Override
  public CreateTxnResult create(CreateTxnCommand txnCommand){
    return productTxnRepository.create(txnCommand);
  }

  @Override
  public PatchTxnResult patch(PatchTxnCommand txnCommand) {
    return productTxnRepository.patch(txnCommand, getNow());
  }

  @Override
  public Product patchTag(PatchProductTagsCommand command) {
    return productAtomicRepository.patchTags(command, getNow());
  }

  @Override
  public long incrementViewCount(String id) {
    return productAtomicRepository.incrementViewCount(id);
  }

  private Instant getNow(){
    return Instant.now(clock);
  }
}
