package com.memecommerce.comment.app.policy.harddelete;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.port.usecase.request.HardDeleteCommentRequest;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public interface HardDeletePolicy {
  void validate(
      UserIdentitySnapshot userIdentitySnapshot,
      Comment comment, HardDeleteCommentRequest request, PostSnapshot postSnapshot);
}
