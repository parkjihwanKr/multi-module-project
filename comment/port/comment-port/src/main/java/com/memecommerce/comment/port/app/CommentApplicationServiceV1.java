package com.memecommerce.comment.port.app;

import com.memecommerce.comment.port.usecase.request.CreateCommentRequest;
import com.memecommerce.comment.port.usecase.request.GetCommentPageRequest;
import com.memecommerce.comment.port.usecase.request.HardDeleteCommentRequest;
import com.memecommerce.comment.port.usecase.request.PatchCommentRequest;
import com.memecommerce.comment.port.usecase.request.SoftDeleteCommentRequest;
import com.memecommerce.comment.port.usecase.response.CreateCommentResponse;
import com.memecommerce.comment.port.usecase.response.GetCommentPageResponse;
import com.memecommerce.comment.port.usecase.response.PatchCommentResponse;
import com.memecommerce.common.pagination.PageResult;

public interface CommentApplicationServiceV1 {
  CreateCommentResponse create(CreateCommentRequest request);
  void softDelete(SoftDeleteCommentRequest request);
  PatchCommentResponse patch(PatchCommentRequest request);
  PageResult<GetCommentPageResponse> getPage(GetCommentPageRequest request);
  void hardDelete(HardDeleteCommentRequest request);
}
