package com.memecommerce.comment.api.converter;

import com.memecommerce.comment.port.usecase.request.CreateCommentRequest;

public class CommentApiConverter {
  private CommentApiConverter(){}

  public static CreateCommentRequest toCreateRequest(
      String sub, String role, String postId, String content){
    return CreateCommentRequest.of(sub, role, postId, content);
  }
}
