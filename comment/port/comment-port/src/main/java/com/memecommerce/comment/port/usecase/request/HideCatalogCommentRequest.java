package com.memecommerce.comment.port.usecase.request;
import com.memecommerce.common.contract.ValidationAssert;
public record HideCatalogCommentRequest(String adminSub, String role, String id) {
  public HideCatalogCommentRequest {
    ValidationAssert.requireNonBlank("adminSub", adminSub);
    ValidationAssert.requireNonBlank("id", id);
  }
}
