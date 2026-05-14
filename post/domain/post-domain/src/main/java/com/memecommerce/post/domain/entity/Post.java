package com.memecommerce.post.domain.entity;

import com.memecommerce.common.entity.InstantEpochMillisConverter;
import java.time.Instant;
import java.util.List;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

@DynamoDbImmutable(builder = Post.Builder.class)
public final class Post {
  public static final String USER_SUB_CREATED_AT_INDEX = "UserSubCreatedAtIndex";
  public static final String STATUS_CREATED_AT_INDEX = "StatusCreatedAtIndex";
  public static final String TYPE_CREATED_AT_INDEX = "TypeCreatedAtIndex";

  private final String id;
  private final String userSub;
  private final String title;
  private final String content;
  private final String type;
  private final String status;
  private final List<String> imageKeyList;
  private final int commentCount;
  private final int reactionCount;
  private final boolean pinned;
  private final boolean deleted;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Instant deletedAt;
  private final Long ver;

  public Post(
      String id,
      String userSub,
      String title,
      String content,
      String type,
      String status,
      List<String> imageKeyList,
      int commentCount,
      int reactionCount,
      boolean pinned,
      boolean deleted,
      Instant createdAt,
      Instant updatedAt,
      Instant deletedAt,
      Long ver) {
    this.id = id;
    this.userSub = userSub;
    this.title = title;
    this.content = content;
    this.type = type;
    this.status = status;
    this.imageKeyList = imageKeyList;
    this.commentCount = commentCount;
    this.reactionCount = reactionCount;
    this.pinned = pinned;
    this.deleted = deleted;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.deletedAt = deletedAt;
    this.ver = ver;
  }

  @DynamoDbPartitionKey
  @DynamoDbAttribute("id")
  public String getId() {
    return id;
  }

  @DynamoDbAttribute("userSub")
  @DynamoDbSecondaryPartitionKey(indexNames = USER_SUB_CREATED_AT_INDEX)
  public String getUserSub() {
    return userSub;
  }

  @DynamoDbAttribute("title")
  public String getTitle() {
    return title;
  }

  @DynamoDbAttribute("content")
  public String getContent() {
    return content;
  }

  @DynamoDbAttribute("type")
  @DynamoDbSecondaryPartitionKey(indexNames = TYPE_CREATED_AT_INDEX)
  public String getType() {
    return type;
  }

  @DynamoDbAttribute("status")
  @DynamoDbSecondaryPartitionKey(indexNames = STATUS_CREATED_AT_INDEX)
  public String getStatus() {
    return status;
  }

  @DynamoDbAttribute("imageKeyList")
  public List<String> getImageKeyList() {
    return imageKeyList;
  }

  @DynamoDbAttribute("commentCount")
  public int getCommentCount() {
    return commentCount;
  }

  @DynamoDbAttribute("reactionCount")
  public int getReactionCount() {
    return reactionCount;
  }

  @DynamoDbAttribute("pinned")
  public boolean isPinned() {
    return pinned;
  }

  @DynamoDbAttribute("deleted")
  public boolean isDeleted() {
    return deleted;
  }

  @DynamoDbAttribute("createdAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(indexNames = {
      USER_SUB_CREATED_AT_INDEX,
      STATUS_CREATED_AT_INDEX,
      TYPE_CREATED_AT_INDEX
  })
  public Instant getCreatedAt() {
    return createdAt;
  }

  @DynamoDbAttribute("updatedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getUpdatedAt() {
    return updatedAt;
  }

  @DynamoDbAttribute("deletedAt")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  public Instant getDeletedAt() {
    return deletedAt;
  }

  @DynamoDbVersionAttribute
  public Long getVer() {
    return ver;
  }

  public Builder toBuilder() {
    return Builder.builder()
        .id(id)
        .userSub(userSub)
        .title(title)
        .content(content)
        .type(type)
        .status(status)
        .imageKeyList(imageKeyList)
        .commentCount(commentCount)
        .reactionCount(reactionCount)
        .pinned(pinned)
        .deleted(deleted)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .deletedAt(deletedAt)
        .ver(ver);
  }

  public static final class Builder {
    private String id;
    private String userSub;
    private String title;
    private String content;
    private String type;
    private String status;
    private List<String> imageKeyList;
    private int commentCount;
    private int reactionCount;
    private boolean pinned;
    private boolean deleted;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant deletedAt;
    private Long ver;

    public Builder() {}

    public static Builder builder() {
      return new Builder();
    }

    public Builder id(String v) { this.id = v; return this; }
    public Builder userSub(String v) { this.userSub = v; return this; }
    public Builder title(String v) { this.title = v; return this; }
    public Builder content(String v) { this.content = v; return this; }
    public Builder type(String v) { this.type = v; return this; }
    public Builder status(String v) { this.status = v; return this; }
    public Builder imageKeyList(List<String> v) { this.imageKeyList = v; return this; }
    public Builder commentCount(int v) { this.commentCount = v; return this; }
    public Builder reactionCount(int v) { this.reactionCount = v; return this; }
    public Builder pinned(boolean v) { this.pinned = v; return this; }
    public Builder deleted(boolean v) { this.deleted = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder deletedAt(Instant v) { this.deletedAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }

    public Post build() {
      return new Post(
          id,
          userSub,
          title,
          content,
          type,
          status,
          imageKeyList,
          commentCount,
          reactionCount,
          pinned,
          deleted,
          createdAt,
          updatedAt,
          deletedAt,
          ver);
    }
  }
}
