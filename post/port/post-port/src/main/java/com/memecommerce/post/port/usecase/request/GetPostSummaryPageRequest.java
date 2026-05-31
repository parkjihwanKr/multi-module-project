package com.memecommerce.post.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetPostSummaryPageRequest {
  private final PageRequest<G> pageRequest;
  private final String sort;
  private final String ownerSub;
  private final String viewerRole;
  private final String status;
  private final Boolean mine;

  @Builder
  private GetPostSummaryPageRequest(
      PageRequest<G> pageRequest,
      String sort,
      String ownerSub,
      String viewerRole,
      String status,
      Boolean mine) {
    this.pageRequest = ValidationAssert.requireNonNull("pageRequest", pageRequest);
    this.sort = ValidationAssert.trimToNull(sort);
    this.ownerSub = ValidationAssert.trimToNull(ownerSub);
    this.viewerRole = ValidationAssert.trimToNull(viewerRole);
    this.status = ValidationAssert.trimToNull(status);
    this.mine = mine == null ? Boolean.FALSE : mine;

    ValidationAssert.requireTrue(
        !isMine() || this.ownerSub != null,
        "mine 조회는 ownerSub가 필요합니다.");
  }

  public static GetPostSummaryPageRequest of(
      PageRequest<G> pageRequest,
      String sort,
      String ownerSub,
      String viewerRole,
      String status,
      Boolean mine) {
    return GetPostSummaryPageRequest.builder()
        .pageRequest(pageRequest)
        .sort(sort)
        .ownerSub(ownerSub)
        .viewerRole(viewerRole)
        .status(status)
        .mine(mine)
        .build();
  }

  public boolean isMine() {
    return Boolean.TRUE.equals(mine);
  }
}
