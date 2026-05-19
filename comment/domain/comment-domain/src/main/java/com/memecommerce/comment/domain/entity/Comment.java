package com.memecommerce.comment.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

@DynamoDbImmutable(builder = Comment.Builder.class)
public final class Comment {
  public static final String POST_ID_CREATED_AT_INDEX = "PostIdCreatedAtIndex";
  public static final String PARENT_COMMENT_ID_CREATED_AT_INDEX = "ParentCommentIdCreatedAtIndex";

  private final String id;
  private final String postId;
  private final String parentCommentId;
  private final String rootCommentId;
  private final String userSub;
  private final String content;
  private final int replyCount;
  private final int reactionCount;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;

  public Comment(
      String id,
      String postId,
      String parentCommentId,
      String rootCommentId,
      String userSub,
      String content,
      int replyCount,
      int reactionCount,
      Instant createdAt,
      Instant updatedAt,
      Long ver) {
    this.id = id;
    this.postId = postId;
    this.parentCommentId = parentCommentId;
    this.rootCommentId = rootCommentId;
    this.userSub = userSub;
    this.content = content;
    this.replyCount = replyCount;
    this.reactionCount = reactionCount;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.ver = ver;
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() {
    return id;
  }

  @DynamoDbAttribute("postId")
  @DynamoDbSecondaryPartitionKey(indexNames = POST_ID_CREATED_AT_INDEX)
  public String getPostId() {
    return postId;
  }

  @DynamoDbAttribute("parentCommentId")
  @DynamoDbSecondaryPartitionKey(indexNames = PARENT_COMMENT_ID_CREATED_AT_INDEX)
  public String getParentCommentId() {
    return parentCommentId;
  }

  @DynamoDbAttribute("rootCommentId")
  public String getRootCommentId() {
    return rootCommentId;
  }

  @DynamoDbAttribute("userSub")
  public String getUserSub() {
    return userSub;
  }

  @DynamoDbAttribute("content")
  public String getContent() {
    return content;
  }

  @DynamoDbAttribute("replyCount")
  public int getReplyCount() {
    return replyCount;
  }

  @DynamoDbAttribute("reactionCount")
  public int getReactionCount() {
    return reactionCount;
  }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(indexNames = {
      POST_ID_CREATED_AT_INDEX,
      PARENT_COMMENT_ID_CREATED_AT_INDEX
  })
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() {
    return updatedAt;
  }

  @DynamoDbVersionAttribute
  public Long getVer() {
    return ver;
  }

  public Builder toBuilder() {
    return Builder.builder()
        .id(id)
        .postId(postId)
        .parentCommentId(parentCommentId)
        .rootCommentId(rootCommentId)
        .userSub(userSub)
        .content(content)
        .replyCount(replyCount)
        .reactionCount(reactionCount)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .ver(ver);
  }

  public static final class Builder {
    private String id;
    private String postId;
    private String parentCommentId;
    private String rootCommentId;
    private String userSub;
    private String content;
    private int replyCount;
    private int reactionCount;
    private Instant createdAt;
    private Instant updatedAt;
    private Long ver;

    public Builder() {}

    public static Builder builder() {
      return new Builder();
    }

    public Builder id(String v) { this.id = v; return this; }
    public Builder postId(String v) { this.postId = v; return this; }
    public Builder parentCommentId(String v) { this.parentCommentId = v; return this; }
    public Builder rootCommentId(String v) { this.rootCommentId = v; return this; }
    public Builder userSub(String v) { this.userSub = v; return this; }
    public Builder content(String v) { this.content = v; return this; }
    public Builder replyCount(int v) { this.replyCount = v; return this; }
    public Builder reactionCount(int v) { this.reactionCount = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }

    public Comment build() {
      return new Comment(
          id,
          postId,
          parentCommentId,
          rootCommentId,
          userSub,
          content,
          replyCount,
          reactionCount,
          createdAt,
          updatedAt,
          ver);
    }
  }
}
