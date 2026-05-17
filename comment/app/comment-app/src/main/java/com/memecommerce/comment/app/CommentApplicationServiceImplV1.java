package com.memecommerce.comment.app;

import com.memecommerce.comment.app.policy.CommentPolicies;
import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.port.app.CommentApplicationServiceV1;
import com.memecommerce.comment.port.service.CommentCommandServiceV1;
import com.memecommerce.comment.port.service.CommentQueryServiceV1;
import com.memecommerce.comment.port.usecase.command.CreateCommentCommand;
import com.memecommerce.comment.port.usecase.command.PatchCommentCommand;
import com.memecommerce.comment.port.usecase.command.SoftDeleteCommentCommand;
import com.memecommerce.comment.port.usecase.request.CreateCommentRequest;
import com.memecommerce.comment.port.usecase.request.PatchCommentRequest;
import com.memecommerce.comment.port.usecase.request.SoftDeleteCommentRequest;
import com.memecommerce.comment.port.usecase.response.CreateCommentResponse;
import com.memecommerce.comment.port.usecase.response.PatchCommentResponse;
import com.memecommerce.post.port.export.PostCommandOutboundPortV1;
import com.memecommerce.post.port.export.PostQueryOutboundPortV1;
import com.memecommerce.post.port.usecase.snapshot.PostSnapshot;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import com.memecommerce.user.port.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommentApplicationServiceImplV1 implements CommentApplicationServiceV1 {
  private static final String ADMIN = "ADMIN";
  private static final String ROLE_ADMIN = "ROLE_ADMIN";

  private final PostQueryOutboundPortV1 postQueryOutboundPort;
  private final PostCommandOutboundPortV1 postCommandOutboundPort;
  private final CommentCommandServiceV1 commandService;
  private final CommentQueryServiceV1 queryService;
  private final CommentPolicies policies;

  private final UserQueryOutboundPortV1 userQueryOutboundPort;

  @Override
  public CreateCommentResponse create(CreateCommentRequest request) {
    // 1) 사용자 조회
    UserIdentitySnapshot userIdentitySnapshot
        = userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 게시글 존재
    PostSnapshot postSnapshot
        = postQueryOutboundPort.getSnapshotById(request.getPostId());

    // 3) 게시글 댓글 생성 검증
    policies.validateCreate(
        postSnapshot.getAccessLevel(), userIdentitySnapshot.getRole(),
        request.getContent());

    // 4) 댓글 생성
    Comment comment = commandService.create(
        CreateCommentCommand.of(
            userIdentitySnapshot.getSub(),
            postSnapshot.getId(),
            request.getContent()));

    // 5) 댓글 생성 후, count 추가
    try {
      postCommandOutboundPort.increaseCommentCount(comment.getPostId());
    } catch (RuntimeException e) {
      commandService.deleteById(comment.getId());
      throw e;
    }

    // 6) 최종 응답
    return CreateCommentResponse.from(comment);
  }

  @Override
  public void softDelete(SoftDeleteCommentRequest request) {
    // 1) 사용자 신원 조회
    UserIdentitySnapshot userIdentitySnapshot
        = userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 댓글 조회
    Comment comment = queryService.getById(request.getId());

    // 3) softDelete 검증
    policies.validateSoftDelete(
        comment, request, userIdentitySnapshot, request.getRole());

    // 4) 댓글 softDelete
    commandService.softDelete(
        SoftDeleteCommentCommand.of(
            comment.getId(), getDefaultMessage(
                comment, userIdentitySnapshot, request.getRole())));
  }

  @Override
  public PatchCommentResponse patch(PatchCommentRequest request) {
    UserIdentitySnapshot userIdentitySnapshot
        = userQueryOutboundPort.getIdentitySnapshot(request.getSub());
    Comment before = queryService.getById(request.getId());
    policies.validatePatch(userIdentitySnapshot, before, request);
    Comment after = commandService.patch(
        PatchCommentCommand.from(request));
    return PatchCommentResponse.from(after);
  }

  private String getDefaultMessage(
      Comment comment, UserIdentitySnapshot userIdentitySnapshot, String requestRole){
    if (comment.getUserSub().equals(userIdentitySnapshot.getSub()))
      return "사용자에 의해 삭제된 댓글입니다.";
    if (isAdmin(userIdentitySnapshot.getRole()) && isAdmin(requestRole))
      return "관리자에 의해 삭제된 댓글입니다.";
    throw new CommentCustomException(CommentExceptionCode.UNAUTHORIZED_DELETE);
  }

  private boolean isAdmin(String role) {
    return ADMIN.equals(role) || ROLE_ADMIN.equals(role);
  }
}
