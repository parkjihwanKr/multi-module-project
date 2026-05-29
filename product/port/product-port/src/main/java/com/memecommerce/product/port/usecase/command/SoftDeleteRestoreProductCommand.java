package com.memecommerce.product.port.usecase.command;

import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.support.ProductAssert;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SoftDeleteRestoreProductCommand {

  private final String id;
  private final String userSub;

  private final ProductStatus expectedStatus;
  private final ProductStatus previousStatus;
  private final ProductStatus targetStatus;

  private final boolean searchable;
  private final String statusCreatedAt;
  private final long expectedVer;

  @Builder
  private SoftDeleteRestoreProductCommand(
      String id,
      String userSub,
      ProductStatus expectedStatus,
      ProductStatus previousStatus,
      ProductStatus targetStatus,
      boolean searchable,
      String statusCreatedAt,
      long expectedVer
  ) {
    this.id = ProductAssert.requireNonBlank("id", id);
    this.userSub = ProductAssert.requireNonBlank("userSub", userSub);
    this.expectedStatus = ProductAssert.requireStatus("expectedStatus", expectedStatus);
    this.previousStatus = previousStatus;
    this.targetStatus = ProductAssert.requireStatus("targetStatus", targetStatus);
    this.searchable = searchable;
    this.statusCreatedAt = ProductAssert.requireNonBlank("statusCreatedAt", statusCreatedAt);
    this.expectedVer = ProductAssert.requirePositive("expectedVer", expectedVer);
  }

  public static SoftDeleteRestoreProductCommand softDelete(
      String id,
      String userSub,
      ProductStatus currentStatus,
      long expectedVer,
      Instant now
  ) {
    // 1) 삭제 가능한 현재 상태 검증
    ProductStatus expectedStatus =
        ProductAssert.requireSoftDeletableStatus(currentStatus);

    // 2) 삭제 Command 생성
    return SoftDeleteRestoreProductCommand.builder()
        .id(id)
        .userSub(userSub)
        .expectedStatus(expectedStatus)
        .previousStatus(expectedStatus)
        .targetStatus(ProductStatus.DELETED)
        .searchable(false)
        .statusCreatedAt(ProductAssert.buildStatusCreatedAt(ProductStatus.DELETED, now))
        .expectedVer(expectedVer)
        .build();
  }

  public static SoftDeleteRestoreProductCommand restore(
      String id,
      String userSub,
      ProductStatus currentStatus,
      ProductStatus previousStatus,
      long expectedVer,
      Instant now
  ) {
    // 1) 현재 상품이 삭제 상태인지 검증
    ProductStatus expectedStatus =
        ProductAssert.requireRestorableCurrentStatus(currentStatus);

    // 2) 복원 가능한 이전 상태인지 검증
    ProductStatus restoreStatus =
        ProductAssert.requireRestorablePreviousStatus(previousStatus);

    // 3) 복원 Command 생성
    return SoftDeleteRestoreProductCommand.builder()
        .id(id)
        .userSub(userSub)
        .expectedStatus(expectedStatus)
        .previousStatus(null)
        .targetStatus(restoreStatus)
        .searchable(true)
        .statusCreatedAt(ProductAssert.buildStatusCreatedAt(restoreStatus, now))
        .expectedVer(expectedVer)
        .build();
  }

  public boolean isRestore() {
    return targetStatus != ProductStatus.DELETED;
  }

  public boolean shouldRemovePreviousStatus() {
    return isRestore();
  }
}