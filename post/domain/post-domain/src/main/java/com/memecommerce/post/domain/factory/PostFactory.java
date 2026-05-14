package com.memecommerce.post.domain.factory;

import com.memecommerce.post.domain.entity.Post;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class PostFactory {

  public Post of(
      String sub, String title, String content, String type,
      List<String> imageKeyList, boolean isPinned, Instant now){
    return Post.Builder.builder()
        .id(UUID.randomUUID().toString())
        .userSub(sub)
        .title(title)
        .content(content)
        .type(type)
        .status("PUBLISHED")
        .imageKeyList(imageKeyList)
        .commentCount(0)
        .reactionCount(0)
        .pinned(isPinned)
        .deleted(false)
        .createdAt(now)
        .updatedAt(now)
        .build();
  }
}
