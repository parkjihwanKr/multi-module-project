package com.memecommerce.product.infra.service;

import com.memecommerce.product.infra.repository.ProductTxnRepositoryImplV1;
import com.memecommerce.product.port.service.ProductCommandServiceV1;
import com.memecommerce.product.port.usecase.command.ApproveRejectProductTxnCommand;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductTxnCommand;
import com.memecommerce.product.port.usecase.result.ApproveRejectProductTxnResult;
import com.memecommerce.product.port.usecase.result.SoftDeleteProductTxnResult;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductCommandServiceImplV1 implements ProductCommandServiceV1 {

  private final Clock clock;
  private final ProductTxnRepositoryImplV1 productTxnRepository;

  @Override
  public ApproveRejectProductTxnResult approve(ApproveRejectProductTxnCommand command) {
    return productTxnRepository.approve(command, getNow());
  }

  @Override
  public ApproveRejectProductTxnResult reject(ApproveRejectProductTxnCommand command) {
    return productTxnRepository.reject(command, getNow());
  }

  @Override
  public SoftDeleteProductTxnResult softDelete(SoftDeleteRestoreProductTxnCommand command) {
    return productTxnRepository.softDelete(command, getNow());
  }

  @Override
  public SoftDeleteProductTxnResult restore(SoftDeleteRestoreProductTxnCommand command) {
    return productTxnRepository.restore(command, getNow());
  }

  private Instant getNow() {
    return Instant.now(clock);
  }
}
