package com.memecommerce.post.port.usecase.snapshot;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.post.domain.entity.Post;
import com.memecommerce.post.domain.entity.PostAccessLevel;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PostSnapshot {
  private final String id;
  private final String accessLevel;

  @Builder
  private PostSnapshot(String id, PostAccessLevel accessLevel){
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.accessLevel = accessLevel.getCode();
  }

  public static PostSnapshot from(Post post){
    return PostSnapshot.builder()
        .id(post.getId())
        .accessLevel(post.getAccessLevel())
        .build();
  }
}
