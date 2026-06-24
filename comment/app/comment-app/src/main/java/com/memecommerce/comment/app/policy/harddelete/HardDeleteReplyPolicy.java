package com.memecommerce.comment.app.policy.harddelete;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.port.usecase.request.HardDeleteReplyRequest;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public interface HardDeleteReplyPolicy {
  void validate(
      UserIdentitySnapshot userIdentitySnapshot,
      Comment comment, HardDeleteReplyRequest request, PostSnapshot postSnapshot);
}
