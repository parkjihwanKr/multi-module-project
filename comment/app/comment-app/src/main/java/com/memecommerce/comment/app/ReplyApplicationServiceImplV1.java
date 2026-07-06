package com.memecommerce.comment.app;

import com.memecommerce.comment.app.policy.CommentPolicies;
import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.port.app.ReplyApplicationServiceV1;
import com.memecommerce.comment.port.service.CommentQueryServiceV1;
import com.memecommerce.comment.port.service.CommentTxnServiceV1;
import com.memecommerce.comment.port.usecase.command.CreateReplyCommand;
import com.memecommerce.comment.port.usecase.command.PatchReplyCommand;
import com.memecommerce.comment.port.usecase.command.SoftDeleteCommentCommand;
import com.memecommerce.comment.port.usecase.query.GetReplyPageQuery;
import com.memecommerce.comment.port.usecase.request.CreateReplyRequest;
import com.memecommerce.comment.port.usecase.request.GetReplyPageRequest;
import com.memecommerce.comment.port.usecase.request.HardDeleteReplyRequest;
import com.memecommerce.comment.port.usecase.request.PatchReplyRequest;
import com.memecommerce.comment.port.usecase.request.SoftDeleteReplyRequest;
import com.memecommerce.comment.port.usecase.response.CreateReplyResponse;
import com.memecommerce.comment.port.usecase.response.GetReplyPageResponse;
import com.memecommerce.comment.port.usecase.response.PatchReplyResponse;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.port.export.service.PostCommandOutboundPortV1;
import com.memecommerce.post.port.export.service.PostQueryOutboundPortV1;
import com.memecommerce.post.port.export.snapshot.PostSnapshot;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ReplyApplicationServiceImplV1 implements ReplyApplicationServiceV1 {
  private static final String ADMIN = "ADMIN";

  private final CommentTxnServiceV1 txnService;
  private final CommentQueryServiceV1 queryService;
  private final CommentPolicies policies;
  private final PostQueryOutboundPortV1 postQueryOutboundPort;
  private final PostCommandOutboundPortV1 postCommandOutboundPort;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;

  @Override
  public CreateReplyResponse create(CreateReplyRequest request) {
    // 1) 사용자 신원 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 부모 댓글 조회
    Comment parentComment = queryService.getById(request.getCommentId());
    PostSnapshot postSnapshot =
        postQueryOutboundPort.getSnapshotById(parentComment.getPostId());

    // 3) 답글 생성 가능 여부 검증
    policies.validateCreateReply(userIdentitySnapshot, parentComment, request, postSnapshot);

    // 4) 답글 생성
    Comment reply = txnService.createReply(
        CreateReplyCommand.from(request, parentComment));

    // 5) 답글 생성 후 부모 댓글의 답글 수 증가 / 게시물 댓글 수 증가
    try {
      postCommandOutboundPort.increaseCommentCount(reply.getPostId());
    } catch (RuntimeException e) {
      // 6) 답글 수 증가 실패 시 생성된 답글 롤백
      txnService.deleteReply(reply);
      throw e;
    }

    // 7) 최종 응답 반환
    return CreateReplyResponse.from(reply);
  }

  @Override
  public PatchReplyResponse patch(PatchReplyRequest request) {
    // 1) 사용자 신원 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 수정 대상 답글 조회
    Comment before = queryService.getById(request.getId());
    PostSnapshot postSnapshot =
        postQueryOutboundPort.getSnapshotById(before.getPostId());

    // 3) 답글 수정 가능 여부 검증
    policies.validatePatchReply(userIdentitySnapshot, before, request, postSnapshot);

    // 4) 답글 수정
    Comment after = txnService.patchReply(PatchReplyCommand.from(request));

    // 5) 최종 응답 반환
    return PatchReplyResponse.from(after);
  }

  @Override
  public void softDelete(SoftDeleteReplyRequest request) {
    // 1) 사용자 신원 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 삭제 대상 답글 조회
    Comment reply = queryService.getById(request.getId());
    PostSnapshot postSnapshot =
        postQueryOutboundPort.getSnapshotById(reply.getPostId());

    // 3) 답글 삭제 가능 여부 검증
    policies.validateSoftDeleteReply(
        reply, request, userIdentitySnapshot, request.getRole(), postSnapshot);

    // 4) 삭제 주체에 맞는 기본 삭제 메시지 생성 후 softDelete 처리
    txnService.softDelete(
        SoftDeleteCommentCommand.of(
            reply.getId(),
            getDefaultMessage(reply, userIdentitySnapshot, request.getRole())));
  }

  @Override
  public PageResult<GetReplyPageResponse> getPage(GetReplyPageRequest request) {
    // 1) 사용자 신원 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 부모 댓글 조회
    Comment comment = queryService.getById(request.getCommentId());
    PostSnapshot postSnapshot =
        postQueryOutboundPort.getSnapshotById(comment.getPostId());

    // 3) 답글 페이지 조회 가능 여부 검증
    policies.validateGetReplyPage(
        userIdentitySnapshot, comment, request, postSnapshot);

    // 4) 부모 댓글 기준 답글 페이지 조회
    PageResult<Comment> commentPage =
        queryService.getReplyPageByCommentId(
            GetReplyPageQuery.of(request.getCommentId(), request.getPageRequest()));

    // 5) 도메인 결과를 응답 객체로 변환
    return commentPage.mapItems(GetReplyPageResponse::from);
  }

  @Override
  public void hardDelete(HardDeleteReplyRequest request) {
    // 1) 사용자 신원 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 답글 조회
    Comment reply = queryService.getById(request.getReplyId());
    PostSnapshot postSnapshot =
        postQueryOutboundPort.getSnapshotById(reply.getPostId());

    // 3) 답글 완전 삭제 정책 검증
    policies.validateHardDeleteReply(userIdentitySnapshot, reply, request, postSnapshot);

    // 4) 대댓글 삭제 및 게시물 댓글 수 감소
    txnService.deleteReply(reply);
    postCommandOutboundPort.decreaseCommentCount(reply.getPostId());
  }

  private String getDefaultMessage(
      Comment comment, UserIdentitySnapshot userIdentitySnapshot, String requestRole) {
    // 1) 작성자 본인 삭제 메시지 반환
    if (comment.getUserSub().equals(userIdentitySnapshot.getSub())) {
      return "사용자에 의해 삭제된 댓글입니다.";
    }

    // 2) 관리자 삭제 메시지 반환
    if (isAdmin(userIdentitySnapshot.getRole()) && isAdmin(requestRole)) {
      return "관리자에 의해 삭제된 댓글입니다.";
    }

    // 3) 작성자도 관리자도 아닌 경우 삭제 거부
    throw new CommentCustomException(CommentExceptionCode.DELETE_NOT_AUTHOR_OR_ADMIN);
  }

  private boolean isAdmin(String role) {
    // 1) 관리자 권한 여부 확인
    return ADMIN.equals(role);
  }
}
