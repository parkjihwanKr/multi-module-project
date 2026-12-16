package com.memecommerce.product.port.usecase.result;

import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.port.usecase.command.SoftDeleteRestoreProductTxnCommand;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SoftDeleteProductTxnResult {

  private final String id;
  private final ProductStatus currentStatus;
  private final String sub;

  @Builder
  private SoftDeleteProductTxnResult(String id, ProductStatus currentStatus, String sub) {
    this.id = id;
    this.currentStatus = currentStatus;
    this.sub = sub;
  }

  public static SoftDeleteProductTxnResult from(
      SoftDeleteRestoreProductTxnCommand command, ProductStatus status) {
    return SoftDeleteProductTxnResult.builder()
        .id(command.getId())
        .currentStatus(status)
        .sub(command.getUserSub())
        .build();
  }
}
