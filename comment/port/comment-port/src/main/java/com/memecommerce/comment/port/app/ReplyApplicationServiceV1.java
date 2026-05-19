package com.memecommerce.comment.port.app;

import com.memecommerce.comment.port.usecase.request.CreateReplyRequest;
import com.memecommerce.comment.port.usecase.request.GetReplyPageRequest;
import com.memecommerce.comment.port.usecase.request.HardDeleteReplyRequest;
import com.memecommerce.comment.port.usecase.request.PatchReplyRequest;
import com.memecommerce.comment.port.usecase.request.SoftDeleteReplyRequest;
import com.memecommerce.comment.port.usecase.response.CreateReplyResponse;
import com.memecommerce.comment.port.usecase.response.GetReplyPageResponse;
import com.memecommerce.comment.port.usecase.response.PatchReplyResponse;
import com.memecommerce.common.pagination.PageResult;

public interface ReplyApplicationServiceV1 {
  CreateReplyResponse create(CreateReplyRequest request);
  PatchReplyResponse patch(PatchReplyRequest request);
  void softDelete(SoftDeleteReplyRequest request);
  PageResult<GetReplyPageResponse> getPage(GetReplyPageRequest request);
  void hardDelete(HardDeleteReplyRequest request);
}
