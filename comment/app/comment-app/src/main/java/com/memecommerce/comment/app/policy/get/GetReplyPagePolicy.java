package com.memecommerce.comment.app.policy.get;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.port.usecase.request.GetReplyPageRequest;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public interface GetReplyPagePolicy {
  void validate(
      UserIdentitySnapshot userIdentitySnapshot, Comment comment,
      GetReplyPageRequest request, PostSnapshot postSnapshot);
}
