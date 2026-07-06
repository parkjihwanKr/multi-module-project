package com.memecommerce.comment.app.policy.create;

import com.memecommerce.post.port.export.snapshot.PostSnapshot;

public interface CreateCommentPolicy {
  void validate(PostSnapshot postSnapshot, String role, String content);
}
