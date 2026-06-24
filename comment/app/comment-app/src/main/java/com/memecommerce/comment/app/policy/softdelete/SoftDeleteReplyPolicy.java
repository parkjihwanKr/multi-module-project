package com.memecommerce.comment.app.policy.softdelete;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.port.usecase.request.SoftDeleteReplyRequest;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public interface SoftDeleteReplyPolicy {
  void validate(
      Comment comment, SoftDeleteReplyRequest request,
      UserIdentitySnapshot userIdentitySnapshot, String role, PostSnapshot postSnapshot);
}
