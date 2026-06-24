package com.memecommerce.comment.infra.ddb.entity;

import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
import java.time.Instant;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

  @DynamoDbImmutable(builder = com.memecommerce.comment.infra.ddb.entity.CommentDdbEntity.Builder.class)
  public final class CommentDdbEntity {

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

  private CommentDdbEntity(Builder builder) {
    this.id = builder.id;
    this.postId = builder.postId;
    this.parentCommentId = builder.parentCommentId;
    this.rootCommentId = builder.rootCommentId;
    this.userSub = builder.userSub;
    this.content = builder.content;
    this.replyCount = builder.replyCount;
    this.reactionCount = builder.reactionCount;
    this.createdAt = builder.createdAt;
    this.updatedAt = builder.updatedAt;
    this.ver = builder.ver;
  }

  public static Builder builder() {
    return new Builder();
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

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder postId(String postId) {
      this.postId = postId;
      return this;
    }

    public Builder parentCommentId(String parentCommentId) {
      this.parentCommentId = parentCommentId;
      return this;
    }

    public Builder rootCommentId(String rootCommentId) {
      this.rootCommentId = rootCommentId;
      return this;
    }

    public Builder userSub(String userSub) {
      this.userSub = userSub;
      return this;
    }

    public Builder content(String content) {
      this.content = content;
      return this;
    }

    public Builder replyCount(int replyCount) {
      this.replyCount = replyCount;
      return this;
    }

    public Builder reactionCount(int reactionCount) {
      this.reactionCount = reactionCount;
      return this;
    }

    public Builder createdAt(Instant createdAt) {
      this.createdAt = createdAt;
      return this;
    }

    public Builder updatedAt(Instant updatedAt) {
      this.updatedAt = updatedAt;
      return this;
    }

    public Builder ver(Long ver) {
      this.ver = ver;
      return this;
    }

    public CommentDdbEntity build() {
      return new CommentDdbEntity(this);
    }
  }
}