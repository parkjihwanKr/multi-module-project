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
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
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

  public void validateCreate(String accessLevel, String role, String content){
    create.validate(accessLevel, role, content);
  }

  public void validateSoftDelete(
      Comment comment, SoftDeleteCommentRequest request,
      UserIdentitySnapshot userIdentitySnapshot, String role) {
    softDelete.validate(comment, request, userIdentitySnapshot, role);
  }

  public void validatePatch(
      UserIdentitySnapshot userIdentitySnapshot,
      Comment comment, PatchCommentRequest request) {
    patch.validate(userIdentitySnapshot, comment, request);
  }

  public void validateCreateReply(
      UserIdentitySnapshot userIdentitySnapshot, Comment comment,
      CreateReplyRequest request) {
    createReply.validate(userIdentitySnapshot, comment, request);
  }

  public void validatePatchReply(
      UserIdentitySnapshot userIdentitySnapshot, Comment reply,
      PatchReplyRequest request) {
    patchReply.validate(userIdentitySnapshot, reply, request);
  }

  public void validateSoftDeleteReply(
      Comment comment, SoftDeleteReplyRequest request,
      UserIdentitySnapshot userIdentitySnapshot, String role){
    softDeleteReply.validate(comment, request, userIdentitySnapshot, role);
  }

  public void validateGetPage(String accessLevel, String role){
    getPage.validate(accessLevel, role);
  }

  public void validateHardDelete(
      UserIdentitySnapshot userIdentitySnapshot,
      Comment comment, HardDeleteCommentRequest request) {
    hardDelete.validate(userIdentitySnapshot, comment, request);
  }

  public void validateGetReplyPage(
      UserIdentitySnapshot userIdentitySnapshot, Comment comment,
      GetReplyPageRequest request) {
    getReplyPage.validate(userIdentitySnapshot, comment, request);
  }

  public void validateHardDeleteReply(
      UserIdentitySnapshot userIdentitySnapshot,
      Comment comment, HardDeleteReplyRequest request) {
    hardDeleteReply.validate(userIdentitySnapshot, comment, request);
  }
}
