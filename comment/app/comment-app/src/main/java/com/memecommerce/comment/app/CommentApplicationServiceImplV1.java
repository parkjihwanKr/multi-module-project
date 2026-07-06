package com.memecommerce.comment.app;

import com.memecommerce.comment.app.policy.CommentPolicies;
import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import com.memecommerce.comment.port.app.CommentApplicationServiceV1;
import com.memecommerce.comment.port.service.CommentQueryServiceV1;
import com.memecommerce.comment.port.service.CommentTxnServiceV1;
import com.memecommerce.comment.port.usecase.command.CreateCommentCommand;
import com.memecommerce.comment.port.usecase.command.PatchCommentCommand;
import com.memecommerce.comment.port.usecase.command.SoftDeleteCommentCommand;
import com.memecommerce.comment.port.usecase.query.GetCommentPageQuery;
import com.memecommerce.comment.port.usecase.request.CreateCommentRequest;
import com.memecommerce.comment.port.usecase.request.GetCommentPageRequest;
import com.memecommerce.comment.port.usecase.request.HardDeleteCommentRequest;
import com.memecommerce.comment.port.usecase.request.PatchCommentRequest;
import com.memecommerce.comment.port.usecase.request.SoftDeleteCommentRequest;
import com.memecommerce.comment.port.usecase.response.CreateCommentResponse;
import com.memecommerce.comment.port.usecase.response.GetCommentPageResponse;
import com.memecommerce.comment.port.usecase.response.PatchCommentResponse;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.post.port.export.service.PostCommandOutboundPortV1;
import com.memecommerce.post.port.export.service.PostQueryOutboundPortV1;
import com.memecommerce.post.port.export.snapshot.PostSnapshot;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CommentApplicationServiceImplV1 implements CommentApplicationServiceV1 {
  private static final String ADMIN = "ADMIN";

  private final PostQueryOutboundPortV1 postQueryOutboundPort;
  private final PostCommandOutboundPortV1 postCommandOutboundPort;
  private final CommentTxnServiceV1 txnService;
  private final CommentQueryServiceV1 queryService;
  private final CommentPolicies policies;
  private final UserQueryOutboundPortV1 userQueryOutboundPort;

  @Override
  public CreateCommentResponse create(CreateCommentRequest request) {
    // 1) 사용자 신원 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 댓글 대상 게시글 조회
    PostSnapshot postSnapshot =
        postQueryOutboundPort.getSnapshotById(request.getPostId());

    // 3) 게시글 접근 권한과 댓글 내용 검증
    policies.validateCreate(
        postSnapshot, userIdentitySnapshot.getRole(),
        request.getContent());

    // 4) 댓글 생성
    Comment comment = txnService.create(
        CreateCommentCommand.of(
            userIdentitySnapshot.getSub(),
            postSnapshot.getId(),
            request.getContent()));

    // 5) 댓글 생성 후 게시글 댓글 수 증가
    try {
      postCommandOutboundPort.increaseCommentCount(comment.getPostId());
    } catch (RuntimeException e) {
      // 6) 댓글 수 증가 실패 시 생성된 댓글 롤백
      txnService.deleteById(comment.getId());
      throw e;
    }

    // 7) 최종 응답 반환
    return CreateCommentResponse.from(comment);
  }

  @Override
  public void softDelete(SoftDeleteCommentRequest request) {
    // 1) 사용자 신원 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 삭제 대상 댓글 조회
    Comment comment = queryService.getById(request.getId());
    PostSnapshot postSnapshot =
        postQueryOutboundPort.getSnapshotById(comment.getPostId());

    // 3) 댓글 삭제 가능 여부 검증
    policies.validateSoftDelete(
        comment, request, userIdentitySnapshot, request.getRole(), postSnapshot);

    // 4) 삭제 주체에 맞는 기본 삭제 메시지 생성 후 softDelete 처리
    txnService.softDelete(
        SoftDeleteCommentCommand.of(
            comment.getId(),
            getDefaultMessage(comment, userIdentitySnapshot, request.getRole())));
  }

  @Override
  public PatchCommentResponse patch(PatchCommentRequest request) {
    // 1) 사용자 신원 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 수정 대상 댓글 조회
    Comment before = queryService.getById(request.getId());
    PostSnapshot postSnapshot =
        postQueryOutboundPort.getSnapshotById(before.getPostId());

    // 3) 댓글 수정 가능 여부 검증
    policies.validatePatch(userIdentitySnapshot, before, request, postSnapshot);

    // 4) 댓글 수정
    Comment after = txnService.patch(
        PatchCommentCommand.from(request));

    // 5) 최종 응답 반환
    return PatchCommentResponse.from(after);
  }

  @Override
  public PageResult<GetCommentPageResponse> getPage(GetCommentPageRequest request) {
    // 1) 사용자 신원 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 댓글 목록 대상 게시글 조회
    PostSnapshot postSnapshot =
        postQueryOutboundPort.getSnapshotById(request.getPostId());

    // 3) 게시글 접근 권한 기준 댓글 페이지 조회 가능 여부 검증
    policies.validateGetPage(
        postSnapshot, userIdentitySnapshot.getRole());

    // 4) 게시글 기준 댓글 페이지 조회
    PageResult<Comment> commentPage =
        queryService.getPageByPostId(
            GetCommentPageQuery.of(
                request.getPostId(), request.getPageRequest()));

    // 5) 도메인 결과를 응답 객체로 변환
    return commentPage.mapItems(GetCommentPageResponse::from);
  }

  @Override
  public void hardDelete(HardDeleteCommentRequest request) {
    // 1) 사용자 신원 조회
    UserIdentitySnapshot userIdentitySnapshot =
        userQueryOutboundPort.getIdentitySnapshot(request.getSub());

    // 2) 댓글 조회
    Comment comment = queryService.getById(request.getId());
    PostSnapshot postSnapshot =
        postQueryOutboundPort.getSnapshotById(comment.getPostId());

    // 3) 댓글 완전 삭제 검증
    policies.validateHardDelete(userIdentitySnapshot, comment, request, postSnapshot);

    // 4) 댓글 완전 삭제 요청 및 게시물 댓글 수 감소
    txnService.deleteById(request.getId());
    postCommandOutboundPort.decreaseCommentCount(comment.getPostId());
  }

  private String getDefaultMessage(
      Comment comment, UserIdentitySnapshot userIdentitySnapshot, String requestRole) {
    // 1) 작성자 본인 삭제 메시지 반환
    if (comment.getUserSub().equals(userIdentitySnapshot.getSub()))
      return "사용자에 의해 삭제된 댓글입니다.";

    // 2) 관리자 삭제 메시지 반환
    if (isAdmin(userIdentitySnapshot.getRole()) && isAdmin(requestRole))
      return "관리자에 의해 삭제된 댓글입니다.";

    // 3) 작성자도 관리자도 아닌 경우 삭제 거부
    throw new CommentCustomException(CommentExceptionCode.UNAUTHORIZED_DELETE);
  }

  private boolean isAdmin(String role) {
    // 1) 관리자 권한 여부 확인
    return ADMIN.equals(role);
  }
}
