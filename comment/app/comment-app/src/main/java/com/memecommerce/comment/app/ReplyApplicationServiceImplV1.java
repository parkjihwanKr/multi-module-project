package com.memecommerce.comment.app;

import com.memecommerce.comment.app.policy.CommentPolicies;
import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.port.app.ReplyApplicationServiceV1;
import com.memecommerce.comment.port.service.CommentCommandServiceV1;
import com.memecommerce.comment.port.service.CommentQueryServiceV1;
import com.memecommerce.comment.port.usecase.command.CreateReplyCommand;
import com.memecommerce.comment.port.usecase.command.IncreaseReplyCountCommand;
import com.memecommerce.comment.port.usecase.command.PatchReplyCommand;
import com.memecommerce.comment.port.usecase.command.SoftDeleteCommentCommand;
import com.memecommerce.comment.port.usecase.request.CreateReplyRequest;
import com.memecommerce.comment.port.usecase.request.PatchReplyRequest;
import com.memecommerce.comment.port.usecase.request.SoftDeleteReplyRequest;
import com.memecommerce.comment.port.usecase.response.CreateReplyResponse;
import com.memecommerce.comment.port.usecase.response.PatchReplyResponse;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ReplyApplicationServiceImplV1 implements ReplyApplicationServiceV1 {
  private static final String ADMIN = "ADMIN";
  private static final String ROLE_ADMIN = "ROLE_ADMIN";

  private final CommentCommandServiceV1 commandService;
  private final CommentQueryServiceV1 queryService;
  private final CommentPolicies policies;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;

  @Override
  public CreateReplyResponse create(CreateReplyRequest request) {
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    Comment parentComment = queryService.getById(request.getCommentId());

    policies.validateCreateReply(userIdentitySnapshot, parentComment, request);

    Comment reply = commandService.createReply(
        CreateReplyCommand.from(request, parentComment));

    try {
      commandService.increaseReplyCount(
          IncreaseReplyCountCommand.of(parentComment.getId()));
    } catch (RuntimeException e) {
      commandService.deleteById(reply.getId());
      throw e;
    }

    return CreateReplyResponse.from(reply);
  }

  @Override
  public PatchReplyResponse patch(PatchReplyRequest request) {
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    Comment before = queryService.getById(request.getId());
    policies.validatePatchReply(userIdentitySnapshot, before, request);
    Comment after = commandService.patchReply(PatchReplyCommand.from(request));
    return PatchReplyResponse.from(after);
  }

  @Override
  public void softDelete(SoftDeleteReplyRequest request) {
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    Comment reply = queryService.getById(request.getId());

    policies.validateSoftDeleteReply(
        reply, request, userIdentitySnapshot, request.getRole());

    commandService.softDelete(
        SoftDeleteCommentCommand.of(
            reply.getId(),
            getDefaultMessage(reply, userIdentitySnapshot, request.getRole())));
  }

  private String getDefaultMessage(
      Comment comment, UserIdentitySnapshot userIdentitySnapshot, String requestRole) {
    if (comment.getUserSub().equals(userIdentitySnapshot.getSub()))
      return "사용자에 의해 삭제된 댓글입니다.";
    if (isAdmin(userIdentitySnapshot.getRole()) && isAdmin(requestRole))
      return "관리자에 의해 삭제된 댓글입니다.";
    throw new CommentCustomException(CommentExceptionCode.DELETE_NOT_AUTHOR_OR_ADMIN);
  }

  private boolean isAdmin(String role) {
    return ADMIN.equals(role) || ROLE_ADMIN.equals(role);
  }
}
