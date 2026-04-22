package com.memecommerce.product.infra.service;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.factory.ProductFactoryV2;
import com.memecommerce.product.port.repository.ProductAtomicRepositoryV1;
import com.memecommerce.product.port.repository.ProductTxnRepositoryV1;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductCommand;
import com.memecommerce.product.port.usecase.command.CreateProductDraftCommand;
import com.memecommerce.product.port.usecase.command.CreateTxnCommand;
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
    // 1) 현재 시간 측정
    Instant now = Instant.now(clock);

    // 2) Product 조립
    Product product = factory.of(
        command.getUserSub(), command.getOwnerNickname(), command.getName(),
        command.getDescription(), command.getPrice(), command.getCoverImageKey(),
        command.getImageKeyList(), command.getCertificateKeyList(),
        now, command.isCertificateVisible());

    // 3) Product 저장 요청
    productAtomicRepository.createDraft(product);

    // 4) 응답
    return product;
  }

  @Override
  public Product update(UpdateProductCommand command) {
    // 1) 현재 시간 측정
    Instant now = Instant.now(clock);

    // 2) 상품 승인 및 반환
    return productAtomicRepository.update(command, now);
  }

  @Override
  public Product approve(ApproveRejectProductCommand command) {
    // 1) 현재 시간 측정
    Instant now = Instant.now(clock);

    // 2) 상품 승인 및 반환
    return productAtomicRepository.approve(command, now);
  }

  @Override
  public Product reject(ApproveRejectProductCommand command) {
    // 1) 현재 시간 측정
    Instant now = Instant.now(clock);

    // 2) 상품 승인 및 반환
    return productAtomicRepository.reject(command, now);
  }
  @Override
  public Product softDelete(ApproveRejectProductCommand command) {
    Instant now = Instant.now(clock);
    return productAtomicRepository.softDelete(command, now);
  }

  @Override
  public Product restore(ApproveRejectProductCommand command) {
    Instant now = Instant.now(clock);
    return productAtomicRepository.restore(command, now);
  }

  @Override
  public CreateTxnResult create(CreateTxnCommand txnCommand){
    Instant now = Instant.now(clock);
    return productTxnRepository.create(txnCommand, now);
  }

  @Override
  public UpdateTxnResult update(UpdateTxnCommand txnCommand) {
    Instant now = Instant.now(clock);
    return productTxnRepository.update(txnCommand, now);
  }
}
