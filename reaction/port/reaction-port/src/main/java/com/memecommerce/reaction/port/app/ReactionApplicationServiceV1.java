package com.memecommerce.reaction.port.app;

import com.memecommerce.reaction.port.usecase.request.CancelReactionRequest;
import com.memecommerce.reaction.port.usecase.request.CreateReactionRequest;
import com.memecommerce.reaction.port.usecase.response.CreateReactionResponse;

public interface ReactionApplicationServiceV1 {
  CreateReactionResponse create(CreateReactionRequest request);
  void cancel(CancelReactionRequest request);
}
