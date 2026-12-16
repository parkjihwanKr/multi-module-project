package com.memecommerce.comment.api.converter;

import com.memecommerce.comment.api.dto.CatalogCommentRequestDto;
import com.memecommerce.comment.port.usecase.request.CreateCatalogCommentRequest;
import com.memecommerce.comment.port.usecase.request.CreateCatalogReplyRequest;
import com.memecommerce.comment.port.usecase.request.PatchCatalogCommentRequest;

public final class CatalogCommentApiConverter {
  private CatalogCommentApiConverter() {}

  public static CreateCatalogCommentRequest toCreateRequest(String sub,
      String commerceCatalogId, CatalogCommentRequestDto.CreateDto dto) {
    return CreateCatalogCommentRequest.of(sub, commerceCatalogId,
        dto.getContent(), dto.getRating());
  }

  public static CreateCatalogReplyRequest toReplyRequest(String sub,
      String parentCommentId, CatalogCommentRequestDto.ReplyDto dto) {
    return CreateCatalogReplyRequest.of(sub, parentCommentId, dto.getContent());
  }

  public static PatchCatalogCommentRequest toPatchRequest(String sub,
      String id, CatalogCommentRequestDto.PatchDto dto) {
    return PatchCatalogCommentRequest.of(sub, id, dto.getContent(), dto.getRating());
  }
}
