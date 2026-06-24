package com.memecommerce.comment.app.policy.create;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.port.usecase.request.CreateReplyRequest;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public interface CreateReplyPolicy {
  void validate(
      UserIdentitySnapshot userIdentitySnapshot, Comment comment,
      CreateReplyRequest request, PostSnapshot postSnapshot);
}
