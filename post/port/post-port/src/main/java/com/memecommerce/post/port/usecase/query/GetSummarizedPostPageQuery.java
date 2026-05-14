package com.memecommerce.post.port.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.post.port.usecase.request.GetSummarizedPostPageRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetSummarizedPostPageQuery {
  private final PageRequest pageRequest;
  private final String sort;
  private final String ownerSub;
  private final String status;
  private final Boolean mine;

  @Builder
  private GetSummarizedPostPageQuery(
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

  public static GetSummarizedPostPageQuery of(
      PageRequest pageRequest, String sort,
      String ownerSub, String status, Boolean mine) {
    return GetSummarizedPostPageQuery.builder()
        .pageRequest(pageRequest)
        .sort(sort)
        .ownerSub(ownerSub)
        .status(status)
        .mine(mine)
        .build();
  }

  public static GetSummarizedPostPageQuery from(GetSummarizedPostPageRequest request){
    return GetSummarizedPostPageQuery.builder()
        .pageRequest(request.getPageRequest())
        .sort(request.getSort())
        .ownerSub(request.getOwnerSub())
        .status(request.getStatus())
        .mine(request.getMine())
        .build();
  }

  public boolean isMine() {
    return Boolean.TRUE.equals(mine);
  }
}
