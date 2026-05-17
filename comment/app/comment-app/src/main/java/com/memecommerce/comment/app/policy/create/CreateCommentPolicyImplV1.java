package com.memecommerce.comment.app.policy.create;

import com.memecommerce.comment.app.policy.CommentContentPolicy;
import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class CreateCommentPolicyImplV1 implements CreateCommentPolicy {

  private final CommentContentPolicy commentContentPolicy;

  @Override
  public void validate(String accessLevel, String role, String content) {
    // 1) 접근 권한 있는지?
    validateAccess(accessLevel, role);

    // 2) Content 안 비속어 검증
    commentContentPolicy.validateContent(content);
  }

  private void validateAccess(String accessLevel, String role){
    // 1) Post에 존재하는 AccessLevel에 따른 사용자의 댓글 권한 부여
    switch (accessLevel) {
      // 1-1) 로그인을 한 사용자를 대상으로만 게시글의 댓글을 달 수 있기에,
      //  PUBLIC, USER POST는 게시글의 댓글을 무조건 달 수 있다.
      case "PUBLIC", "USER" -> {
        return;
      }
      // 1-2) SELLER 대상의 게시글을 접근/이용하기 위해서는
      // SELLER, ILLUSTRATOR, ADMIN만 사용 가능함으로 로그인 대상으로는 USER만 접근 금지
      case "SELLER" -> {
        if (role.equals("USER"))
          throw new CommentCustomException(
              CommentExceptionCode.CREATE_SELLER_POST_USER_FORBIDDEN);
      }
      // 1-3) ADMIN 대상의 게시글 접근/이용하기 위해서는
      // ADMIN만 댓글을 달 수 있게 함.
      case "ADMIN" -> {
        if (!role.equals("ADMIN"))
          throw new CommentCustomException(
              CommentExceptionCode.CREATE_ADMIN_POST_NON_ADMIN_FORBIDDEN);
      }
      default -> throw new CommentCustomException(
          CommentExceptionCode.NOT_EXIST_ACCESS_LEVEL);
    }
  }
}
