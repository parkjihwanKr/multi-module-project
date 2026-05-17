package com.memecommerce.comment.app.policy.get;

import com.memecommerce.comment.domain.exception.CommentCustomException;
import com.memecommerce.comment.domain.exception.CommentExceptionCode;

public class GetCommentPagePolicyImplV1 implements GetCommentPagePolicy{

  public void validate(String accessLevel, String role) {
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
