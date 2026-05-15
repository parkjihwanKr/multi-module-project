package com.memecommerce.post.port.usecase.query;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.post.domain.entity.PostAccessLevel;
import com.memecommerce.post.port.usecase.request.GetPostSummaryPageRequest;
import java.util.List;
import java.util.Locale;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class GetSummarizedPostPageQuery {
  private final PageRequest pageRequest;
  private final String sort;
  private final String ownerSub;
  private final String viewerRole;
  private final List<PostAccessLevel> visibleAccessLevels;
  private final String status;
  private final Boolean mine;

  @Builder
  private GetSummarizedPostPageQuery(
      PageRequest pageRequest,
      String sort,
      String ownerSub,
      String viewerRole,
      String status,
      Boolean mine) {
    this.pageRequest = ValidationAssert.requireNonNull("pageRequest", pageRequest);
    this.sort = ValidationAssert.trimToNull(sort);
    this.ownerSub = ValidationAssert.trimToNull(ownerSub);
    this.viewerRole = ValidationAssert.trimToNull(viewerRole);
    this.visibleAccessLevels = PostAccessLevel.visibleTo(this.viewerRole);
    this.status = ValidationAssert.trimToNull(status);
    this.mine = mine == null ? Boolean.FALSE : mine;

    ValidationAssert.requireTrue(
        !isMine() || this.ownerSub != null,
        "mine 조회는 ownerSub가 필요합니다.");
  }

  public static GetSummarizedPostPageQuery of(
      PageRequest pageRequest, String sort,
      String ownerSub, String viewerRole, String status, Boolean mine) {
    return GetSummarizedPostPageQuery.builder()
        .pageRequest(pageRequest)
        .sort(sort)
        .ownerSub(ownerSub)
        .viewerRole(viewerRole)
        .status(status)
        .mine(mine)
        .build();
  }

  public static GetSummarizedPostPageQuery from(GetPostSummaryPageRequest request){
    return GetSummarizedPostPageQuery.builder()
        .pageRequest(request.getPageRequest())
        .sort(request.getSort())
        .ownerSub(request.getOwnerSub())
        .viewerRole(request.getViewerRole())
        .status(request.getStatus())
        .mine(request.getMine())
        .build();
  }

  public boolean isMine() {
    return Boolean.TRUE.equals(mine);
  }

  public boolean canShowFixedPosts() {
    return !isMine() && "ADMIN".equals(normalizeRole(viewerRole));
  }

  private static String normalizeRole(String role) {
    if (role == null || role.isBlank()) return null;
    String normalized = role.trim().toUpperCase(Locale.ROOT);
    return normalized.startsWith("ROLE_")
        ? normalized.substring("ROLE_".length())
        : normalized;
  }
}
