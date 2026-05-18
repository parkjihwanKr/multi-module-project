package com.memecommerce.reaction.app.policy.get;

import com.memecommerce.reaction.domain.exception.ReactionCustomException;
import com.memecommerce.reaction.domain.exception.ReactionExceptionCode;
import com.memecommerce.reaction.port.usecase.request.GetReactionSummaryPageRequest;

public class GetReactionSummaryPagePolicyImplV1 implements GetReactionSummaryPagePolicy{

  public void validate(GetReactionSummaryPageRequest request) {
    if (request == null
        || request.getTargetType() == null
        || request.getTargetId() == null
        || request.getTargetId().isBlank()
        || request.getEmojiType() == null
        || request.getSort() == null
        || request.getPageRequest() == null) {
      throw new ReactionCustomException(ReactionExceptionCode.INVALID_ARGUMENT);
    }
  }
}
