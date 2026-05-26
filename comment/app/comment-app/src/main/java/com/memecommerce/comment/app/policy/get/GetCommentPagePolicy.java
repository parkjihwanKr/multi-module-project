package com.memecommerce.comment.app.policy.get;

import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;

public interface GetCommentPagePolicy {
  void validate(PostSnapshot postSnapshot, String role);
}
