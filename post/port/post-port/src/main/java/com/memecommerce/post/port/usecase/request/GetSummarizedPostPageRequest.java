package com.memecommerce.post.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetSummarizedPostPageRequest {
  private final PageRequest pageRequest;
  private final String sort;
  private final String ownerSub;
  private final String status;
  private final Boolean mine;

  @Builder
  private GetSummarizedPostPageRequest(
      PageRequest pageRequest,
      String sort,
      String ownerSub,
      String status,
      Boolean mine) {
    this.pageRequest = ValidationAssert.requireNonNull("pageRequest", pageRequest);
    this.sort = ValidationAssert.trimToNull(sort);
    this.ownerSub = ValidationAssert.trimToNull(ownerSub);
    this.status = ValidationAssert.trimToNull(status);
    this.mine = mine == null ? Boolean.FALSE : mine;

    ValidationAssert.requireTrue(
        !isMine() || this.ownerSub != null,
        "mine 조회는 ownerSub가 필요합니다.");
  }

  public static GetSummarizedPostPageRequest of(
      PageRequest pageRequest,
      String sort,
      String ownerSub,
      String status,
      Boolean mine) {
    return GetSummarizedPostPageRequest.builder()
        .pageRequest(pageRequest)
        .sort(sort)
        .ownerSub(ownerSub)
        .status(status)
        .mine(mine)
        .build();
  }

  public boolean isMine() {
    return Boolean.TRUE.equals(mine);
  }
}
