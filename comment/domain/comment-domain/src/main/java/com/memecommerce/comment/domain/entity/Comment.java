package com.memecommerce.comment.domain.entity;

import java.time.Instant;

public final class Comment {

  private final String id;
  private final String postId;
  private final String commerceCatalogId;
  private final Integer rating;
  private final String moderationStatus;
  private final String moderationReason;
  private final String parentCommentId;
  private final String rootCommentId;
  private final String userSub;
  private final String content;
  private final int replyCount;
  private final int reactionCount;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Long ver;

  private Comment(Builder builder) {
    this.id = builder.id;
    this.postId = builder.postId;
    this.commerceCatalogId = builder.commerceCatalogId;
    this.rating = builder.rating;
    this.moderationStatus = builder.moderationStatus;
    this.moderationReason = builder.moderationReason;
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

  public String getId() {
    return id;
  }

  public String getPostId() {
    return postId;
  }

  public String getCommerceCatalogId() {
    return commerceCatalogId;
  }

  public Integer getRating() {
    return rating;
  }

  public String getModerationStatus() { return moderationStatus; }
  public String getModerationReason() { return moderationReason; }

  public String getParentCommentId() {
    return parentCommentId;
  }

  public String getRootCommentId() {
    return rootCommentId;
  }

  public String getUserSub() {
    return userSub;
  }

  public String getContent() {
    return content;
  }

  public int getReplyCount() {
    return replyCount;
  }

  public int getReactionCount() {
    return reactionCount;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public Long getVer() {
    return ver;
  }

  public Builder toBuilder() {
    return builder()
        .id(id)
        .postId(postId)
        .commerceCatalogId(commerceCatalogId)
        .rating(rating)
        .moderationStatus(moderationStatus)
        .moderationReason(moderationReason)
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
    private String commerceCatalogId;
    private Integer rating;
    private String moderationStatus;
    private String moderationReason;
    private String parentCommentId;
    private String rootCommentId;
    private String userSub;
    private String content;
    private int replyCount;
    private int reactionCount;
    private Instant createdAt;
    private Instant updatedAt;
    private Long ver;

    private Builder() {}

    public Builder id(String id) {
      this.id = id;
      return this;
    }

    public Builder postId(String postId) {
      this.postId = postId;
      return this;
    }

    public Builder commerceCatalogId(String commerceCatalogId) {
      this.commerceCatalogId = commerceCatalogId;
      return this;
    }

    public Builder rating(Integer rating) {
      this.rating = rating;
      return this;
    }

    public Builder moderationStatus(String moderationStatus) {
      this.moderationStatus = moderationStatus;
      return this;
    }

    public Builder moderationReason(String moderationReason) {
      this.moderationReason = moderationReason;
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

    public Comment build() {
      return new Comment(this);
    }
  }
}
