package com.memecommerce.comment.port.usecase.response;

import com.memecommerce.comment.domain.entity.Comment;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateCommentResponse {

  @Builder
  private CreateCommentResponse(){

  }

  public static CreateCommentResponse from(Comment comment){
    return CreateCommentResponse.builder().build();
  }
}
