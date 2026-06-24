package com.memecommerce.reaction.app.policy;

import com.memecommerce.comment.port.usecase.snapshot.CommentSnapshot;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackImageSnapshot;
import com.memecommerce.memeemoji.port.usecase.snapshot.MemeEmojiPackSnapshot;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.reaction.app.policy.cancel.CancelReactionPolicy;
import com.memecommerce.reaction.app.policy.create.CreateReactionPolicy;
import com.memecommerce.reaction.app.policy.get.GetReactionSummaryPagePolicy;
import com.memecommerce.reaction.app.policy.patch.PatchReactionPolicy;
import com.memecommerce.reaction.domain.entity.Reaction;
import com.memecommerce.reaction.port.usecase.request.CancelReactionRequest;
import com.memecommerce.reaction.port.usecase.request.CreateReactionRequest;
import com.memecommerce.reaction.port.usecase.request.GetReactionSummaryPageRequest;
import com.memecommerce.reaction.port.usecase.request.PatchReactionRequest;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ReactionPolicies {
  private final CreateReactionPolicy create;
  private final CancelReactionPolicy cancel;
  private final GetReactionSummaryPagePolicy getSummaryPage;
  private final PatchReactionPolicy patch;

  public void validateCreate(
      UserIdentitySnapshot userIdentitySnapshot,
      PostSnapshot postSnapshot,
      CommentSnapshot commentSnapshot,
      MemeEmojiPackSnapshot memeEmojiPackSnapshot,
      EmojiPackImageSnapshot emojiImageSnapshot,
      CreateReactionRequest request,
      boolean reactionAlreadyExists) {
    create.validate(
        userIdentitySnapshot,
        postSnapshot,
        commentSnapshot,
        memeEmojiPackSnapshot,
        emojiImageSnapshot,
        request,
        reactionAlreadyExists);
  }

  public void validateCancel(
      UserIdentitySnapshot userIdentitySnapshot, Reaction reaction,
      CancelReactionRequest request, PostSnapshot postSnapshot) {
    cancel.validate(userIdentitySnapshot, reaction, request, postSnapshot);
  }

  public void validateGetSummaryPage(
      PostSnapshot postSnapshot,
      CommentSnapshot commentSnapshot,
      GetReactionSummaryPageRequest request) {
    getSummaryPage.validate(postSnapshot, commentSnapshot, request);
  }

  public void validatePatch(
      UserIdentitySnapshot userIdentitySnapshot,
      Reaction reaction,
      PatchReactionRequest request,
      PostSnapshot postSnapshot,
      CommentSnapshot commentSnapshot, MemeEmojiPackSnapshot memeEmojiPackSnapshot,
      EmojiPackImageSnapshot emojiImageSnapshot){
    patch.validate(
        userIdentitySnapshot,
        reaction,
        request,
        postSnapshot,
        commentSnapshot,
        memeEmojiPackSnapshot,
        emojiImageSnapshot);
  }
}
