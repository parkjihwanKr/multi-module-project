package com.memecommerce.comment.app.policy;

import com.memecommerce.comment.app.policy.create.CreateCommentPolicy;
import com.memecommerce.comment.app.policy.create.CreateReplyPolicy;
import com.memecommerce.comment.app.policy.get.GetCommentPagePolicy;
import com.memecommerce.comment.app.policy.get.GetReplyPagePolicy;
import com.memecommerce.comment.app.policy.harddelete.HardDeletePolicy;
import com.memecommerce.comment.app.policy.harddelete.HardDeleteReplyPolicy;
import com.memecommerce.comment.app.policy.patch.PatchCommentPolicy;
import com.memecommerce.comment.app.policy.patch.PatchReplyPolicy;
import com.memecommerce.comment.app.policy.softdelete.SoftDeleteCommentPolicy;
import com.memecommerce.comment.app.policy.softdelete.SoftDeleteReplyPolicy;
import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.port.usecase.request.CreateReplyRequest;
import com.memecommerce.comment.port.usecase.request.GetReplyPageRequest;
import com.memecommerce.comment.port.usecase.request.HardDeleteCommentRequest;
import com.memecommerce.comment.port.usecase.request.HardDeleteReplyRequest;
import com.memecommerce.comment.port.usecase.request.PatchCommentRequest;
import com.memecommerce.comment.port.usecase.request.PatchReplyRequest;
import com.memecommerce.comment.port.usecase.request.SoftDeleteCommentRequest;
import com.memecommerce.comment.port.usecase.request.SoftDeleteReplyRequest;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommentPolicies {

  private final CreateCommentPolicy create;
  private final SoftDeleteCommentPolicy softDelete;
  private final PatchCommentPolicy patch;
  private final CreateReplyPolicy createReply;
  private final PatchReplyPolicy patchReply;
  private final SoftDeleteReplyPolicy softDeleteReply;
  private final GetCommentPagePolicy getPage;
  private final GetReplyPagePolicy getReplyPage;
  private final HardDeletePolicy hardDelete;
  private final HardDeleteReplyPolicy hardDeleteReply;

  public void validateCreate(PostSnapshot postSnapshot, String role, String content){
    create.validate(postSnapshot, role, content);
  }

  public void validateSoftDelete(
      Comment comment, SoftDeleteCommentRequest request,
      UserIdentitySnapshot userIdentitySnapshot, String role, PostSnapshot postSnapshot) {
    softDelete.validate(comment, request, userIdentitySnapshot, role, postSnapshot);
  }

  public void validatePatch(
      UserIdentitySnapshot userIdentitySnapshot,
      Comment comment, PatchCommentRequest request, PostSnapshot postSnapshot) {
    patch.validate(userIdentitySnapshot, comment, request, postSnapshot);
  }

  public void validateCreateReply(
      UserIdentitySnapshot userIdentitySnapshot, Comment comment,
      CreateReplyRequest request, PostSnapshot postSnapshot) {
    createReply.validate(userIdentitySnapshot, comment, request, postSnapshot);
  }

  public void validatePatchReply(
      UserIdentitySnapshot userIdentitySnapshot, Comment reply,
      PatchReplyRequest request, PostSnapshot postSnapshot) {
    patchReply.validate(userIdentitySnapshot, reply, request, postSnapshot);
  }

  public void validateSoftDeleteReply(
      Comment comment, SoftDeleteReplyRequest request,
      UserIdentitySnapshot userIdentitySnapshot, String role, PostSnapshot postSnapshot){
    softDeleteReply.validate(comment, request, userIdentitySnapshot, role, postSnapshot);
  }

  public void validateGetPage(PostSnapshot postSnapshot, String role){
    getPage.validate(postSnapshot, role);
  }

  public void validateHardDelete(
      UserIdentitySnapshot userIdentitySnapshot,
      Comment comment, HardDeleteCommentRequest request, PostSnapshot postSnapshot) {
    hardDelete.validate(userIdentitySnapshot, comment, request, postSnapshot);
  }

  public void validateGetReplyPage(
      UserIdentitySnapshot userIdentitySnapshot, Comment comment,
      GetReplyPageRequest request, PostSnapshot postSnapshot) {
    getReplyPage.validate(userIdentitySnapshot, comment, request, postSnapshot);
  }

  public void validateHardDeleteReply(
      UserIdentitySnapshot userIdentitySnapshot,
      Comment comment, HardDeleteReplyRequest request, PostSnapshot postSnapshot) {
    hardDeleteReply.validate(userIdentitySnapshot, comment, request, postSnapshot);
  }
}
