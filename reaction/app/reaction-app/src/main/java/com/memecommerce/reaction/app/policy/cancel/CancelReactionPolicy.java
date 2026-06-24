package com.memecommerce.reaction.app.policy.cancel;

import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.port.usecase.request.CancelReactionRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public interface CancelReactionPolicy {
  void validate(
      UserIdentitySnapshot userIdentitySnapshot, Reaction reaction,
      CancelReactionRequest request, PostSnapshot postSnapshot);
}
