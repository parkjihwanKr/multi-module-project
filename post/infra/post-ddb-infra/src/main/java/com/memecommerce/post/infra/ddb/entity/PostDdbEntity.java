package com.memecommerce.post.infra.ddb.entity;

import com.memecommerce.platform.aws.ddb.converter.InstantEpochMillisConverter;
import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.entity.PostAccessLevel;
import com.memecommerce.post.domain.entity.PostStatus;
import com.memecommerce.post.infra.ddb.converter.PostAccessLevelConverter;
import com.memecommerce.post.infra.ddb.converter.PostStatusConverter;
import java.time.Instant;
import java.util.List;
import software.amazon.awssdk.enhanced.dynamodb.extensions.annotations.DynamoDbVersionAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbAttribute;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbImmutable;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondaryPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSecondarySortKey;

@DynamoDbImmutable(builder = PostDdbEntity.Builder.class)
public final class PostDdbEntity {

  public static final String USER_SUB_CREATED_AT_INDEX = "UserSubCreatedAtIndex";
  public static final String STATUS_CREATED_AT_INDEX = "StatusCreatedAtIndex";
  public static final String TYPE_CREATED_AT_INDEX = "TypeCreatedAtIndex";
  public static final String FIXED_UNTIL_INDEX = "FixedUntilIndex";

  private final String id;
  private final String userSub;
  private final String title;
  private final String content;
  private final String type;
  private final PostStatus status;
  private final PostAccessLevel accessLevel;
  private final List<String> imageKeyList;
  private final String representativeImageKey;
  private final int commentCount;
  private final int reactionCount;
  private final boolean pinned;
  private final String fixedIndexKey;
  private final Instant fixedUntil;
  private final boolean deleted;
  private final Instant createdAt;
  private final Instant updatedAt;
  private final Instant deletedAt;
  private final Long ver;

  public PostDdbEntity(
      String id,
      String userSub,
      String title,
      String content,
      String type,
      PostStatus status,
      PostAccessLevel accessLevel,
      List<String> imageKeyList,
      String representativeImageKey,
      int commentCount,
      int reactionCount,
      boolean pinned,
      String fixedIndexKey,
      Instant fixedUntil,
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
    this.accessLevel = accessLevel == null ? PostAccessLevel.PUBLIC : accessLevel;
    this.imageKeyList = imageKeyList;
    this.representativeImageKey = representativeImageKey;
    this.commentCount = commentCount;
    this.reactionCount = reactionCount;
    this.pinned = pinned;
    this.fixedIndexKey = fixedIndexKey;
    this.fixedUntil = fixedUntil;
    this.deleted = deleted;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.deletedAt = deletedAt;
    this.ver = ver;
  }

  public static PostDdbEntity from(Post domain) {
    return Builder.builder()
        .id(domain.getId())
        .userSub(domain.getUserSub())
        .title(domain.getTitle())
        .content(domain.getContent())
        .type(domain.getType())
        .status(domain.getStatus())
        .accessLevel(domain.getAccessLevel())
        .imageKeyList(domain.getImageKeyList())
        .representativeImageKey(domain.getRepresentativeImageKey())
        .commentCount(domain.getCommentCount())
        .reactionCount(domain.getReactionCount())
        .pinned(domain.isPinned())
        .fixedIndexKey(domain.getFixedIndexKey())
        .fixedUntil(domain.getFixedUntil())
        .deleted(domain.isDeleted())
        .createdAt(domain.getCreatedAt())
        .updatedAt(domain.getUpdatedAt())
        .deletedAt(domain.getDeletedAt())
        .ver(domain.getVer())
        .build();
  }

  public Post toDomain() {
    return Post.Builder.builder()
        .id(id)
        .userSub(userSub)
        .title(title)
        .content(content)
        .type(type)
        .status(status)
        .accessLevel(accessLevel)
        .imageKeyList(imageKeyList)
        .representativeImageKey(representativeImageKey)
        .commentCount(commentCount)
        .reactionCount(reactionCount)
        .pinned(pinned)
        .fixedIndexKey(fixedIndexKey)
        .fixedUntil(fixedUntil)
        .deleted(deleted)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .deletedAt(deletedAt)
        .ver(ver)
        .build();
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
  @DynamoDbConvertedBy(PostStatusConverter.class)
  @DynamoDbSecondaryPartitionKey(indexNames = STATUS_CREATED_AT_INDEX)
  public PostStatus getStatus() {
    return status;
  }

  @DynamoDbAttribute("accessLevel")
  @DynamoDbConvertedBy(PostAccessLevelConverter.class)
  public PostAccessLevel getAccessLevel() {
    return accessLevel;
  }

  @DynamoDbAttribute("imageKeyList")
  public List<String> getImageKeyList() {
    return imageKeyList;
  }

  @DynamoDbAttribute("representativeImageKey")
  public String getRepresentativeImageKey() {
    return representativeImageKey;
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

  @DynamoDbAttribute("fixedIndexKey")
  @DynamoDbSecondaryPartitionKey(indexNames = FIXED_UNTIL_INDEX)
  public String getFixedIndexKey() {
    return fixedIndexKey;
  }

  @DynamoDbAttribute("fixedUntil")
  @DynamoDbConvertedBy(InstantEpochMillisConverter.class)
  @DynamoDbSecondarySortKey(indexNames = FIXED_UNTIL_INDEX)
  public Instant getFixedUntil() {
    return fixedUntil;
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

  public static final class Builder {
    private String id;
    private String userSub;
    private String title;
    private String content;
    private String type;
    private PostStatus status;
    private PostAccessLevel accessLevel;
    private List<String> imageKeyList;
    private String representativeImageKey;
    private int commentCount;
    private int reactionCount;
    private boolean pinned;
    private String fixedIndexKey;
    private Instant fixedUntil;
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
    public Builder status(PostStatus v) { this.status = v; return this; }
    public Builder accessLevel(PostAccessLevel v) { this.accessLevel = v; return this; }
    public Builder imageKeyList(List<String> v) { this.imageKeyList = v; return this; }
    public Builder representativeImageKey(String v) { this.representativeImageKey = v; return this; }
    public Builder commentCount(int v) { this.commentCount = v; return this; }
    public Builder reactionCount(int v) { this.reactionCount = v; return this; }
    public Builder pinned(boolean v) { this.pinned = v; return this; }
    public Builder fixedIndexKey(String v) { this.fixedIndexKey = v; return this; }
    public Builder fixedUntil(Instant v) { this.fixedUntil = v; return this; }
    public Builder deleted(boolean v) { this.deleted = v; return this; }
    public Builder createdAt(Instant v) { this.createdAt = v; return this; }
    public Builder updatedAt(Instant v) { this.updatedAt = v; return this; }
    public Builder deletedAt(Instant v) { this.deletedAt = v; return this; }
    public Builder ver(Long v) { this.ver = v; return this; }

    public PostDdbEntity build() {
      return new PostDdbEntity(
          id,
          userSub,
          title,
          content,
          type,
          status,
          accessLevel,
          imageKeyList,
          representativeImageKey,
          commentCount,
          reactionCount,
          pinned,
          fixedIndexKey,
          fixedUntil,
          deleted,
          createdAt,
          updatedAt,
          deletedAt,
          ver);
    }
  }
}