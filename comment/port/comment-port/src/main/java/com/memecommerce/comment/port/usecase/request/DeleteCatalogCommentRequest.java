package com.memecommerce.comment.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class DeleteCatalogCommentRequest {
  private final String sub;
  private final String id;

  @Builder
  private DeleteCatalogCommentRequest(String sub, String id) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
  }

  public static DeleteCatalogCommentRequest of(String sub, String id){
    return DeleteCatalogCommentRequest.builder()
        .sub(sub)
        .id(id)
        .build();
  }
}
