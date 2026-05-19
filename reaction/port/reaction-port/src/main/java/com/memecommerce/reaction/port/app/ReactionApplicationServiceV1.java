package com.memecommerce.reaction.port.app;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.reaction.port.usecase.request.CancelReactionRequest;
import com.memecommerce.reaction.port.usecase.request.CreateReactionRequest;
import com.memecommerce.reaction.port.usecase.request.GetReactionSummaryPageRequest;
import com.memecommerce.reaction.port.usecase.request.PatchReactionRequest;
import com.memecommerce.reaction.port.usecase.response.CreateReactionResponse;
import com.memecommerce.reaction.port.usecase.response.GetReactionSummaryPageResponse;
import com.memecommerce.reaction.port.usecase.response.PatchReactionResponse;

public interface ReactionApplicationServiceV1 {
  CreateReactionResponse create(CreateReactionRequest request);
  void cancel(CancelReactionRequest request);
  PageResult<GetReactionSummaryPageResponse> getSummaryPage(
      GetReactionSummaryPageRequest request);
  PatchReactionResponse patch(PatchReactionRequest request);
}
