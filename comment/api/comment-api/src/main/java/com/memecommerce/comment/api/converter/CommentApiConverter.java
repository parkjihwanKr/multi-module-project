package com.memecommerce.comment.api.converter;

import com.memecommerce.comment.port.usecase.request.CreateCommentRequest;
import com.memecommerce.comment.port.usecase.request.CreateReplyRequest;
import com.memecommerce.comment.port.usecase.request.GetCommentPageRequest;
import com.memecommerce.comment.port.usecase.request.GetReplyPageRequest;
import com.memecommerce.comment.port.usecase.request.HardDeleteCommentRequest;
import com.memecommerce.comment.port.usecase.request.HardDeleteReplyRequest;
import com.memecommerce.comment.port.usecase.request.PatchCommentRequest;
import com.memecommerce.comment.port.usecase.request.PatchReplyRequest;
import com.memecommerce.comment.port.usecase.request.SoftDeleteCommentRequest;
import com.memecommerce.comment.port.usecase.request.SoftDeleteReplyRequest;
import com.memecommerce.common.pagination.PageRequest;

public class CommentApiConverter {
  private CommentApiConverter(){}

  public static CreateCommentRequest toCreateRequest(
      String sub, String role, String postId, String content){
    return CreateCommentRequest.of(sub, role, postId, content);
  }

  public static SoftDeleteCommentRequest toSoftDeleteRequest(
      String id, String sub, String role){
    return SoftDeleteCommentRequest.of(id, sub, role);
  }

  public static PatchCommentRequest toPatchRequest(
      String id, String sub, String role, String content){
    return PatchCommentRequest.of(id, sub, role, content);
  }

  public static GetCommentPageRequest toGetPageRequest(
      String postId, String sub, String role, PageRequest<G> pageRequest) {
    return GetCommentPageRequest.of(postId, sub, role, pageRequest);
  }

  public static HardDeleteCommentRequest toHardDeleteRequest(
      String id, String sub, String role){
    return HardDeleteCommentRequest.of(id, sub, role);
  }

  public static CreateReplyRequest toCreateReplyRequest(
      String sub, String role, String postId, String content){
    return CreateReplyRequest.of(sub, role, postId, content);
  }

  public static SoftDeleteReplyRequest toSoftDeleteReplyRequest(
      String id, String commentId, String sub, String role){
    return SoftDeleteReplyRequest.of(id, commentId, sub, role);
  }

  public static PatchReplyRequest toPatchReplyRequest(
      String id, String commentId, String sub, String role, String content){
    // String sub, String commentId, String role, String id, String content
    return PatchReplyRequest.of(sub, commentId, role, id, content);
  }

  public static GetReplyPageRequest toGetReplyPageRequest(
      String commentId, String sub, String role, PageRequest<G> pageRequest) {
    return GetReplyPageRequest.of(commentId, sub, role, pageRequest);
  }

  public static HardDeleteReplyRequest toHardDeleteReplyRequest(
      String commentId, String replyId, String sub, String role){
    return HardDeleteReplyRequest.of(commentId, replyId, sub, role);
  }
}
