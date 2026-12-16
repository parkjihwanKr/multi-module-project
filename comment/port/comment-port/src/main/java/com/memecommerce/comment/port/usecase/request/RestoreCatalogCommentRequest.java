package com.memecommerce.comment.port.usecase.request;
import com.memecommerce.common.contract.ValidationAssert;
public record RestoreCatalogCommentRequest(String adminSub, String role, String id) {
  public RestoreCatalogCommentRequest {
    ValidationAssert.requireNonBlank("adminSub", adminSub);
    ValidationAssert.requireNonBlank("id", id);
  }
}
