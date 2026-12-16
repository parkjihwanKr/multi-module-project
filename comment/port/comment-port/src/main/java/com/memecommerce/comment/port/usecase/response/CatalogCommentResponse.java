package com.memecommerce.comment.port.usecase.response;

import com.memecommerce.comment.domain.entity.Comment;
import com.memecommerce.common.contract.response.UseCaseSupport;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public record CatalogCommentResponse(
    String id, String commerceCatalogId, String parentCommentId, String rootCommentId,
    String authorKey,
    String content, Integer rating, int replyCount,
    String moderationStatus, String moderationReason, String createdAt, String updatedAt) {
  public static CatalogCommentResponse from(Comment comment) {
    boolean hidden = "HIDDEN".equals(comment.getModerationStatus());
    boolean authorDeleted = "AUTHOR_DELETED".equals(comment.getModerationStatus());
    return new CatalogCommentResponse(comment.getId(), comment.getCommerceCatalogId(),
        comment.getParentCommentId(), comment.getRootCommentId(), authorKey(comment.getUserSub()),
        hidden ? "숨김 처리된 후기입니다." : comment.getContent(),
        authorDeleted ? null : comment.getRating(), comment.getReplyCount(),
        comment.getModerationStatus() == null ? "VISIBLE" : comment.getModerationStatus(),
        comment.getModerationReason(), UseCaseSupport.isoInstant(comment.getCreatedAt()),
        UseCaseSupport.isoInstant(comment.getUpdatedAt()));
  }

  public static String authorKey(String sub) {
    if (sub == null || sub.isBlank()) return null;
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
          .digest(sub.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256을 사용할 수 없습니다.", exception);
    }
  }
}
