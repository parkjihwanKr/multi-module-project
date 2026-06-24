package com.memecommerce.comment.app.policy.patch;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.port.usecase.request.PatchReplyRequest;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;

public interface PatchReplyPolicy {
  void validate(
      UserIdentitySnapshot userIdentitySnapshot,
      Comment reply,
      PatchReplyRequest request,
      PostSnapshot postSnapshot);
}
