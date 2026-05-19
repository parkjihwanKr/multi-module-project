package com.memecommerce.emoji.port.usecase.query;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.emoji.domain.entity.EmojiIndexHint;
import com.memecommerce.emoji.domain.entity.EmojiStatus;
import com.memecommerce.emoji.port.usecase.request.GetSummarizedEmojiPackPageRequest;
import com.memecommerce.emoji.port.usecase.sort.EmojiSortType;
import java.util.Objects;
import lombok.Getter;

@Getter
public final class GetSummarizedEmojiQuery {
  private final EmojiIndexHint index;
  private final EmojiSortType sort;
  private final boolean asc;
  private final PageRequest pageRequest;
  private final boolean mine;
  private final String ownerSub;
  private final EmojiStatus status;

  private GetSummarizedEmojiQuery(Builder b) {
    this.index = Objects.requireNonNull(b.index, "index");
    this.sort = Objects.requireNonNull(b.sort, "sort");
    this.asc = b.asc;
    this.pageRequest = Objects.requireNonNull(b.pageRequest, "pageRequest");
    this.mine = b.mine;
    this.ownerSub = b.ownerSub;
    this.status = b.status;
  }

  public static GetSummarizedEmojiQuery from(GetSummarizedEmojiPackPageRequest request) {
    Builder b = new Builder();

    boolean mine = Boolean.TRUE.equals(request.getMine());
    EmojiSortType sort = request.getSort() == null ? EmojiSortType.LATEST : request.getSort();
    boolean asc = sort == EmojiSortType.OLDEST;

    PageRequest pageRequest = request.getPageRequest();
    int size = pageRequest == null || pageRequest.getSize() <= 0 ? 20 : pageRequest.getSize();
    String cursor = pageRequest == null ? null : pageRequest.getCursor();

    b.mine(mine)
        .sort(sort)
        .asc(asc)
        .pageRequest(PageRequest.of(size, cursor))
        .ownerSub(mine ? request.getOwnerSub() : null)
        .status(request.getStatus());

    normalizeDefaults(b);
    validateCompatibility(b);

    return b.build();
  }

  private static void normalizeDefaults(Builder b) {
    if (b.mine) {
      b.index(EmojiIndexHint.OWNER_SUB_CREATED_AT);
    } else {
      b.index(EmojiIndexHint.STATUS_CREATED_AT);
      if (b.status == null) {
        b.status(EmojiStatus.ACTIVE);
      }
    }
  }

  private static void validateCompatibility(Builder b) {
    if (b.pageRequest == null) {
      throw new IllegalArgumentException("pageRequest is required.");
    }

    if (b.pageRequest.getSize() <= 0) {
      throw new IllegalArgumentException("pageRequest.size must be > 0.");
    }

    if (b.mine && (b.ownerSub == null || b.ownerSub.isBlank())) {
      throw new IllegalArgumentException("ownerSub is required when mine=true.");
    }
  }

  public Integer getSize() {
    return pageRequest.getSize();
  }

  public String getCursor() {
    return pageRequest.getCursor();
  }

  public static final class Builder {
    private EmojiIndexHint index;
    private EmojiSortType sort;
    private boolean asc;
    private PageRequest pageRequest;
    private boolean mine;
    private String ownerSub;
    private EmojiStatus status;

    public Builder index(EmojiIndexHint v) {
      this.index = v;
      return this;
    }

    public Builder sort(EmojiSortType v) {
      this.sort = v;
      return this;
    }

    public Builder asc(boolean v) {
      this.asc = v;
      return this;
    }

    public Builder pageRequest(PageRequest v) {
      this.pageRequest = v;
      return this;
    }

    public Builder mine(boolean v) {
      this.mine = v;
      return this;
    }

    public Builder ownerSub(String v) {
      this.ownerSub = v;
      return this;
    }

    public Builder status(EmojiStatus v) {
      this.status = v;
      return this;
    }

    public GetSummarizedEmojiQuery build() {
      return new GetSummarizedEmojiQuery(this);
    }
  }
}