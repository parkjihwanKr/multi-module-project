package com.memecommerce.reaction.app.policy.get;

import com.memecommerce.comment.port.export.snapshot.CommentSnapshot;
import com.memecommerce.post.port.export.snapshot.PostSnapshot;
import com.memecommerce.reaction.port.usecase.request.GetReactionSummaryPageRequest;

public interface GetReactionSummaryPagePolicy {
  void validate(
      PostSnapshot postSnapshot,
      CommentSnapshot commentSnapshot,
      GetReactionSummaryPageRequest request);
}
