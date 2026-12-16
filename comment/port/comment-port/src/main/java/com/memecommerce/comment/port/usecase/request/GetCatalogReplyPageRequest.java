package com.memecommerce.comment.port.usecase.request;
import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
public record GetCatalogReplyPageRequest(String parentCommentId, PageRequest pageRequest) {
  public GetCatalogReplyPageRequest {
    ValidationAssert.requireNonBlank("parentCommentId", parentCommentId);
    ValidationAssert.requireNonNull("pageRequest", pageRequest);
  }
}
