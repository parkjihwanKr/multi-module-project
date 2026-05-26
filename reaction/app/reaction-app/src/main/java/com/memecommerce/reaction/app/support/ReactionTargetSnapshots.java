package com.memecommerce.reaction.app.support;

import com.memecommerce.comment.port.usecase.snapshot.CommentSnapshot;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;

public final class ReactionTargetSnapshots {

  private final PostSnapshot postSnapshot;
  private final CommentSnapshot commentSnapshot;

  private ReactionTargetSnapshots(PostSnapshot postSnapshot, CommentSnapshot commentSnapshot) {
    this.postSnapshot = postSnapshot;
    this.commentSnapshot = commentSnapshot;
  }

  public static ReactionTargetSnapshots post(PostSnapshot postSnapshot) {
    return new ReactionTargetSnapshots(postSnapshot, null);
  }

  public static ReactionTargetSnapshots comment(CommentSnapshot commentSnapshot) {
    return new ReactionTargetSnapshots(null, commentSnapshot);
  }

  public static ReactionTargetSnapshots comment(
      PostSnapshot postSnapshot, CommentSnapshot commentSnapshot) {
    return new ReactionTargetSnapshots(postSnapshot, commentSnapshot);
  }

  public PostSnapshot getPostSnapshot() {
    return postSnapshot;
  }

  public CommentSnapshot getCommentSnapshot() {
    return commentSnapshot;
  }
}
