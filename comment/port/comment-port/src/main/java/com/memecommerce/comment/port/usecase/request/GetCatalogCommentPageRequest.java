package com.memecommerce.comment.port.usecase.request;
import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.pagination.PageRequest;
public record GetCatalogCommentPageRequest(String commerceCatalogId, PageRequest pageRequest) {
  public GetCatalogCommentPageRequest {
    ValidationAssert.requireNonBlank("commerceCatalogId", commerceCatalogId);
    ValidationAssert.requireNonNull("pageRequest", pageRequest);
  }
}
