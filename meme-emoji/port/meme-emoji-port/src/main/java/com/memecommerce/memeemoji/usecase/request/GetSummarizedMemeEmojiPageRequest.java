package com.memecommerce.memeemoji.usecase.request;


import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import com.memecommerce.memeemoji.usecase.sort.MemeEmojiSortType;
import lombok.Builder;
import lombok.Getter;
import com.memecommerce.common.pagination.PageRequest;
@Getter
public final class GetSummarizedMemeEmojiPageRequest {
  private final PageRequest pageRequest;
  private final MemeEmojiSortType sort;
  private final MemeEmojiStatus status;
  private final String ownerSub;
  private final Boolean mine;

  @Builder
  private GetSummarizedMemeEmojiPageRequest(
      PageRequest pageRequest, MemeEmojiSortType sort,
      String ownerSub, MemeEmojiStatus status, Boolean mine) {
    this.pageRequest = pageRequest;
    this.sort = sort == null ? MemeEmojiSortType.LATEST : sort;
    this.ownerSub = ownerSub;
    this.status = status;
    this.mine = mine != null && mine;
  }

  public static GetSummarizedMemeEmojiPageRequest of(
      PageRequest pageRequest, MemeEmojiSortType sort,
      String ownerSub, MemeEmojiStatus status, Boolean mine) {
    return GetSummarizedMemeEmojiPageRequest.builder()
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