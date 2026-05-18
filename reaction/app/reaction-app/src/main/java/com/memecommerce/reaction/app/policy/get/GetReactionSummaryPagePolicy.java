package com.memecommerce.reaction.app.policy.get;

import com.memecommerce.reaction.port.usecase.request.GetReactionSummaryPageRequest;

public interface GetReactionSummaryPagePolicy {
  void validate(GetReactionSummaryPageRequest request);
}
