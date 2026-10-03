package com.memecommerce.comment.port.service;

import com.memecommerce.comment.port.usecase.request.*;
import com.memecommerce.comment.port.usecase.response.CatalogCommentResponse;
import com.memecommerce.common.pagination.PageResult;

public interface CatalogCommentServiceV1 {
  CatalogCommentResponse create(CreateCatalogCommentRequest request);
  CatalogCommentResponse reply(CreateCatalogReplyRequest request);
  PageResult<CatalogCommentResponse> getPage(GetCatalogCommentPageRequest request);
  PageResult<CatalogCommentResponse> getReplies(GetCatalogReplyPageRequest request);
  CatalogCommentResponse patch(PatchCatalogCommentRequest request);
  void deleteByAuthor(DeleteCatalogCommentRequest request);
  void hideForProfanity(HideCatalogCommentRequest request);
  void restoreAfterAppeal(RestoreCatalogCommentRequest request);
}
