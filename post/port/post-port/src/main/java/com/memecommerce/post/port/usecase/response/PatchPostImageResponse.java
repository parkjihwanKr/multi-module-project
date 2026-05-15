package com.memecommerce.post.port.usecase.response;

import com.memecommerce.post.domain.entity.Post;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class PatchPostImageResponse {
  private final String id;
  private final String userSub;
  private final List<String> imageKeyList;
  private final String representativeImageKey;
  private final String updatedAt;

  @Builder
  private PatchPostImageResponse(
      String id,
      String userSub,
      List<String> imageKeyList,
      String representativeImageKey,
      Instant updatedAt) {
    this.id = id;
    this.userSub = userSub;
    this.imageKeyList = imageKeyList == null ? List.of() : List.copyOf(imageKeyList);
    this.representativeImageKey = representativeImageKey;
    this.updatedAt = PostResponseSupport.isoInstant(updatedAt);
  }

  public static PatchPostImageResponse from(Post post) {
    if (post == null) return null;
    return PatchPostImageResponse.builder()
        .id(post.getId())
        .userSub(post.getUserSub())
        .imageKeyList(post.getImageKeyList())
        .representativeImageKey(post.getRepresentativeImageKey())
        .updatedAt(post.getUpdatedAt())
        .build();
  }
}
