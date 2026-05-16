package com.memecommerce.comment.port.app;

import com.memecommerce.comment.port.usecase.request.CreateCommentRequest;
import com.memecommerce.comment.port.usecase.response.CreateCommentResponse;

public interface CommentApplicationServiceV1 {
  CreateCommentResponse create(CreateCommentRequest request);
}
