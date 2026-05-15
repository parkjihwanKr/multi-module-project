package com.memecommerce.post.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class PatchPostImageRequest {
  private static final int MAX_IMAGE_COUNT = 10;

  private final String sub;
  private final String role;
  private final String id;
  private final List<String> imageKeyList;
  private final List<S3ObjectMeta> images;
  private final String representativeImageKey;

  @Builder
  private PatchPostImageRequest(
      String sub,
      String role,
      String id,
      List<String> imageKeyList,
      List<S3ObjectMeta> images,
      String representativeImageKey) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.role = ValidationAssert.trimToNull(role);
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.imageKeyList = validateImageKeyList(imageKeyList);
    this.images = validateImages(images);
    this.representativeImageKey = ValidationAssert.trimToNull(representativeImageKey);

    if (!hasImagePatch()) {
      throw new PostCustomException(PostExceptionCode.INVALID_ARGUMENT);
    }
  }

  public static PatchPostImageRequest of(
      String sub,
      String role,
      String id,
      List<String> imageKeyList,
      List<S3ObjectMeta> images,
      String representativeImageKey) {
    return PatchPostImageRequest.builder()
        .sub(sub)
        .role(role)
        .id(id)
        .imageKeyList(imageKeyList)
        .images(images)
        .representativeImageKey(representativeImageKey)
        .build();
  }

  public boolean hasImagePatch() {
    return imageKeyList != null || images != null || representativeImageKey != null;
  }

  private static List<String> validateImageKeyList(List<String> imageKeyList) {
    if (imageKeyList == null) return null;
    if (imageKeyList.size() > MAX_IMAGE_COUNT) {
      throw new PostCustomException(PostExceptionCode.MAX_IMAGE_COUNT);
    }
    return List.copyOf(imageKeyList);
  }

  private static List<S3ObjectMeta> validateImages(List<S3ObjectMeta> images) {
    if (images == null) return null;
    if (images.size() > MAX_IMAGE_COUNT) {
      throw new PostCustomException(PostExceptionCode.MAX_IMAGE_COUNT);
    }
    return List.copyOf(images);
  }
}
