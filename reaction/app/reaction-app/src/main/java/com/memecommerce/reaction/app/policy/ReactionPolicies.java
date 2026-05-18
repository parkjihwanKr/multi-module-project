package com.memecommerce.reaction.app.policy;

import com.memecommerce.comment.port.snapshot.CommentSnapshot;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiSnapshot;
import com.memecommerce.memeemoji.usecase.snapshot.MemeEmojiSnapshot;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.reaction.app.policy.create.CreateCommentReactionPolicy;
import com.memecommerce.reaction.app.policy.create.CreatePostReactionPolicy;
import com.memecommerce.reaction.app.policy.create.CreateReactionPolicy;
import com.memecommerce.reaction.app.policy.delete.DeleteCommentReactionPolicy;
import com.memecommerce.reaction.app.policy.delete.DeletePostReactionPolicy;
import com.memecommerce.reaction.app.policy.get.GetCommentReactionPagePolicy;
import com.memecommerce.reaction.app.policy.get.GetPostReactionPagePolicy;
import com.memecommerce.reaction.app.policy.patch.PatchCommentReactionPolicy;
import com.memecommerce.reaction.app.policy.patch.PatchPostReactionPolicy;
import com.memecommerce.reaction.port.usecase.request.CreateCommentReactionRequest;
import com.memecommerce.reaction.port.usecase.request.CreatePostReactionRequest;
import com.memecommerce.reaction.port.usecase.request.CreateReactionRequest;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ReactionPolicies {
  private final CreateReactionPolicy create;
  private final CreatePostReactionPolicy createPost;
  private final CreateCommentReactionPolicy createComment;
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

  public void validateCreatePost(
      UserIdentitySnapshot userIdentitySnapshot, PostSnapshot postSnapshot,
      MemeEmojiSnapshot memeEmojiSnapshot, EmojiSnapshot emojiSnapshot,
      CreatePostReactionRequest request){
    createPost.validate(
        userIdentitySnapshot, postSnapshot, memeEmojiSnapshot, emojiSnapshot, request);
  }

  public void validateCreateComment(
      UserIdentitySnapshot userIdentitySnapshot, CommentSnapshot commentSnapshot,
      MemeEmojiSnapshot memeEmojiSnapshot, EmojiSnapshot emojiSnapshot,
      CreateCommentReactionRequest request) {
    createComment.validate(
        userIdentitySnapshot, commentSnapshot, memeEmojiSnapshot, emojiSnapshot, request);
  }
}
