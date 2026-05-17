package com.memecommerce.comment.port.app;

import com.memecommerce.comment.port.usecase.request.CreateReplyRequest;
import com.memecommerce.comment.port.usecase.request.PatchReplyRequest;
import com.memecommerce.comment.port.usecase.request.SoftDeleteReplyRequest;
import com.memecommerce.comment.port.usecase.response.CreateReplyResponse;
import com.memecommerce.comment.port.usecase.response.PatchReplyResponse;

public interface ReplyApplicationServiceV1 {
  CreateReplyResponse create(CreateReplyRequest request);
  PatchReplyResponse patch(PatchReplyRequest request);
  void softDelete(SoftDeleteReplyRequest request);
}
