package com.memecommerce.post.domain.factory;

import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.entity.PostAccessLevel;
import com.memecommerce.post.domain.entity.PostStatus;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

public class PostFactory {

  public Post of(
      String sub, String title, String content, String type,
      PostAccessLevel accessLevel, List<String> imageKeyList,
      String representativeImageKey, boolean isPinned, Instant now){
    return Post.Builder.builder()
        .id(UUID.randomUUID().toString())
        .userSub(sub)
        .title(title)
        .content(content)
        .type(type)
        .status(PostStatus.PUBLISHED)
        .accessLevel(accessLevel)
        .imageKeyList(imageKeyList)
        .representativeImageKey(representativeImageKey)
        .commentCount(0)
        .reactionCount(0)
        .pinned(isPinned)
        .fixedIndexKey(isPinned ? "FIXED" : null)
        .fixedUntil(isPinned ? now.plus(14, ChronoUnit.DAYS) : null)
        .deleted(false)
        .createdAt(now)
        .updatedAt(now)
        .build();
  }
}
