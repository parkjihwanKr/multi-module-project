package com.memecommerce.product.infra.service;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.factory.ProductFactoryV2;
import com.memecommerce.product.port.repository.ProductAtomicRepositoryV1;
import com.memecommerce.product.port.repository.ProductTxnRepositoryV1;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductCommand;
import com.memecommerce.product.port.usecase.command.CreateProductDraftCommand;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductCommand;
import com.memecommerce.product.port.usecase.command.UpdateProductCommand;
import com.memecommerce.product.port.usecase.command.UpdateTxnCommand;
import com.memecommerce.product.port.usecase.result.CreateTxnResult;
import com.memecommerce.product.port.usecase.result.UpdateTxnResult;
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
  public Product createDraft(CreateProductDraftCommand command){
    // 2) Product 조립
    Product product = factory.of(
        command.getUserSub(), command.getOwnerNickname(), command.getName(),
        command.getDescription(), command.getPrice(), command.getCoverImageKey(),
        command.getImageKeyList(), command.getCertificateKeyList(),
        getNow(), command.isCertificateVisible());

    // 3) Product 저장 요청
    productAtomicRepository.createDraft(product);

    // 4) 응답
    return product;
  }

  @Override
  public Product update(UpdateProductCommand command) {
    return productAtomicRepository.update(command, getNow());
  }

  @Override
  public Product approve(ApproveRejectProductCommand command) {
    return productAtomicRepository.approve(command, getNow());
  }

  @Override
  public Product reject(ApproveRejectProductCommand command) {
    return productAtomicRepository.reject(command, getNow());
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
    return productTxnRepository.create(txnCommand, getNow());
  }

  @Override
  public UpdateTxnResult update(UpdateTxnCommand txnCommand) {
    return productTxnRepository.update(txnCommand, getNow());
  }
  
  private Instant getNow(){
    return Instant.now(clock);
  }
}
