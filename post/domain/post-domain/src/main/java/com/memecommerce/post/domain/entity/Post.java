package com.memecommerce.post.domain.entity;

import java.time.Instant;
import java.util.List;

public final class Post {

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

  public Post(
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

  public String getId() {
    return id;
  }

  public String getUserSub() {
    return userSub;
  }

  public String getTitle() {
    return title;
  }

  public String getContent() {
    return content;
  }

  public String getType() {
    return type;
  }

  public PostStatus getStatus() {
    return status;
  }

  public PostAccessLevel getAccessLevel() {
    return accessLevel;
  }

  public List<String> getImageKeyList() {
    return imageKeyList;
  }

  public String getRepresentativeImageKey() {
    return representativeImageKey;
  }

  public int getCommentCount() {
    return commentCount;
  }

  public int getReactionCount() {
    return reactionCount;
  }

  public boolean isPinned() {
    return pinned;
  }

  public String getFixedIndexKey() {
    return fixedIndexKey;
  }

  public Instant getFixedUntil() {
    return fixedUntil;
  }

  public boolean isDeleted() {
    return deleted;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public Instant getDeletedAt() {
    return deletedAt;
  }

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
        .ver(ver);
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

    public Post build() {
      return new Post(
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