package com.memecommerce.product.app.policy.softdelete;

import com.memecommerce.product.contract.usecase.request.DeleteProductRequest;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import java.time.Instant;

public class DeleteProductPolicyImplV1 implements DeleteProductPolicy {

  private static final long DELETE_RETRY_GUARD_SECONDS = 30L;

  @Override
  public void validate(
      DeleteProductRequest request,
      Instant now,
      UserIdentitySnapshot userIdentitySnapshot,
      Product product) {
    // 1) 필수 객체 검증
    validateRequiredObjects(request, now, userIdentitySnapshot, product);

    // 2) 요청자/소유자 검증
    validateOwner(request, userIdentitySnapshot, product);

    // 3) 요청자 역할 검증
    validateRole(userIdentitySnapshot);

    // 4) 연속 삭제/복원 요청 방지 검증
    validateRetryGuard(product, now);

    // 5) 요청 유형별 상태 검증
    if (request.isFlags()) {
      validateSoftDelete(product);
      return;
    }

    validateRestore(product);
  }

  private void validateRequiredObjects(
      DeleteProductRequest request,
      Instant now,
      UserIdentitySnapshot userIdentitySnapshot,
      Product product) {
    // 1) 요청 객체 검증
    if (request == null) {
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_DELETE_REQUEST_REQUIRED);
    }

    // 2) 요청 시간 검증
    if (now == null) {
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_DELETE_TIME_REQUIRED);
    }

    // 3) 요청자 스냅샷 검증
    if (userIdentitySnapshot == null) {
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_DELETE_CALLER_REQUIRED);
    }

    // 4) 상품 스냅샷 검증
    if (product == null) {
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_DELETE_TARGET_REQUIRED);
    }
  }

  private void validateOwner(
      DeleteProductRequest request, UserIdentitySnapshot userIdentitySnapshot, Product product) {
    // 1) 요청자 sub 검증
    if (request.getUserSub() == null || request.getUserSub().isBlank()) {
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_CALLER_SUB_REQUIRED);
    }

    // 2) 사용자 스냅샷 sub 검증
    if (userIdentitySnapshot.getSub() == null || userIdentitySnapshot.getSub().isBlank()) {
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_CALLER_SUB_REQUIRED);
    }

    // 3) 상품 소유자 sub 검증
    if (product.getUserSub() == null || product.getUserSub().isBlank()) {
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_OWNER_REQUIRED);
    }

    // 4) 요청 sub와 인증 sub 일치 검증
    if (!request.getUserSub().equals(userIdentitySnapshot.getSub())) {
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_OWNER);
    }

    // 5) 상품 소유자와 요청자 일치 검증
    if (!product.getUserSub().equals(userIdentitySnapshot.getSub())) {
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_OWNER);
    }
  }

  private void validateRole(UserIdentitySnapshot userIdentitySnapshot) {
    // 1) 역할 값이 없으면 역할 기반 차단은 수행하지 않는다.
    if (userIdentitySnapshot.getRole() == null || userIdentitySnapshot.getRole().isBlank()) {
      return;
    }

    // 2) 차단 역할 검증
    // 기존 코드의 SELLER 차단은 일반적인 상품 판매자 삭제/복원 흐름과 충돌할 수 있음.
    // 정말 SELLER가 상품 삭제/복원을 하면 안 되는 정책일 때만 유지한다.
    if ("BLOCKED".equalsIgnoreCase(userIdentitySnapshot.getRole())) {
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_ROLE_FORBIDDEN);
    }
  }

  private void validateRetryGuard(Product product, Instant now) {
    // 1) updatedAt이 없으면 재시도 방지 검증을 생략한다.
    if (product.getUpdatedAt() == null) {
      return;
    }

    // 2) 최근 상태 변경 직후 요청인지 검증
    if (product.getUpdatedAt().plusSeconds(DELETE_RETRY_GUARD_SECONDS).isAfter(now)) {
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_DELETE_TOO_FAST);
    }
  }

  private void validateSoftDelete(Product product) {
    // 1) 이미 삭제된 상품인지 검증
    if (product.getStatus() == ProductStatus.DELETED) {
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_IS_DELETED);
    }

    // 2) 삭제 가능한 상품 상태인지 검증
    if (!ProductStatus.isAvailableDelete(product.getStatus())) {
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_SOFT_DELETE_NOT_ALLOWED_STATUS);
    }
  }

  private void validateRestore(Product product) {
    // 1) 삭제된 상품인지 검증
    if (product.getStatus() != ProductStatus.DELETED) {
      throw new ProductCustomException(ProductExceptionCode.PRODUCT_IS_NOT_DELETED);
    }

    // 2) 복원에 필요한 이전 상태 존재 여부 검증
    if (product.getPreviousStatus() == null) {
      throw new ProductCustomException(
          ProductExceptionCode.PRODUCT_RESTORE_PREVIOUS_STATUS_REQUIRED);
    }

    // 3) 복원 가능한 이전 상태인지 검증
    if (!ProductStatus.isAvailableRestore(product.getPreviousStatus())) {
      throw new ProductCustomException(
          ProductExceptionCode.PRODUCT_RESTORE_PREVIOUS_STATUS_INVALID);
    }
  }
}
