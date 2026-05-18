package com.memecommerce.reaction.app.policy;

import com.memecommerce.comment.port.snapshot.CommentSnapshot;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiSnapshot;
import com.memecommerce.memeemoji.usecase.snapshot.MemeEmojiSnapshot;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.reaction.app.policy.cancel.CancelReactionPolicy;
import com.memecommerce.reaction.app.policy.create.CreateReactionPolicy;
import com.memecommerce.reaction.app.policy.delete.DeleteCommentReactionPolicy;
import com.memecommerce.reaction.app.policy.delete.DeletePostReactionPolicy;
import com.memecommerce.reaction.app.policy.get.GetCommentReactionPagePolicy;
import com.memecommerce.reaction.app.policy.get.GetPostReactionPagePolicy;
import com.memecommerce.reaction.app.policy.get.GetReactionSummaryPagePolicy;
import com.memecommerce.reaction.app.policy.patch.PatchCommentReactionPolicy;
import com.memecommerce.reaction.app.policy.patch.PatchPostReactionPolicy;
import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.port.usecase.request.CancelReactionRequest;
import com.memecommerce.reaction.port.usecase.request.CreateReactionRequest;
import com.memecommerce.reaction.port.usecase.request.GetReactionSummaryPageRequest;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ReactionPolicies {
  private final CreateReactionPolicy create;
  private final CancelReactionPolicy cancel;
  private final GetReactionSummaryPagePolicy getSummaryPage;
  private final PatchPostReactionPolicy patchPost;
  private final PatchCommentReactionPolicy patchComment;
  private final DeletePostReactionPolicy deletePost;
  private final DeleteCommentReactionPolicy deleteComment;
  private final GetCommentReactionPagePolicy getCommentPage;
  private final GetPostReactionPagePolicy getPostPage;

  public void validateCreate(
      UserIdentitySnapshot userIdentitySnapshot,
      PostSnapshot postSnapshot,
      CommentSnapshot commentSnapshot,
      MemeEmojiSnapshot memeEmojiSnapshot,
      EmojiSnapshot emojiSnapshot,
      CreateReactionRequest request) {
    create.validate(
        userIdentitySnapshot,
        postSnapshot,
        commentSnapshot,
        memeEmojiSnapshot,
        emojiSnapshot,
        request);
  }

  public void validateCancel(
      UserIdentitySnapshot userIdentitySnapshot, Reaction reaction,
      CancelReactionRequest request) {
    cancel.validate(userIdentitySnapshot, reaction, request);
  }

  public void validateGetSummaryPage(
      GetReactionSummaryPageRequest request) {
    getSummaryPage.validate(request);
  }
}
