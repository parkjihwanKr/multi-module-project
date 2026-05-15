package com.memecommerce.post.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreatePostRequest {
  private static final int MAX_IMAGE_COUNT = 10;

  private final String sub;
  private final String title;
  private final String content;
  private final String type;
  private final List<String> imageKeyList;
  private final List<S3ObjectMeta> images;
  private final String representativeImageKey;
  private final String role;
  private final String accessLevel;
  private final boolean pinned;

  @Builder
  private CreatePostRequest(
      String sub,
      String title,
      String content,
      String type,
      List<String> imageKeyList,
      List<S3ObjectMeta> images,
      String representativeImageKey,
      String role,
      String accessLevel,
      boolean pinned){
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.title = ValidationAssert.requireNonBlank("title", title);
    this.content = ValidationAssert.requireNonBlank("content", content);
    this.type = normalizeType(type);
    this.imageKeyList = validateImageKeyList(imageKeyList);
    this.images = validateImages(images);
    this.representativeImageKey = ValidationAssert.trimToNull(representativeImageKey);
    this.role = role;
    this.accessLevel = accessLevel == null ? "PUBLIC" : accessLevel;
    this.pinned = pinned;
  }

  public static CreatePostRequest of(
      String sub,
      String title,
      String content,
      String type,
      List<String> imageKeyList,
      List<S3ObjectMeta> images,
      String representativeImageKey,
      String role,
      String accessLevel,
      boolean pinned){
    return CreatePostRequest.builder()
        .sub(sub)
        .title(title)
        .content(content)
        .type(type)
        .imageKeyList(imageKeyList)
        .images(images)
        .representativeImageKey(representativeImageKey)
        .role(role)
        .accessLevel(accessLevel)
        .pinned(pinned)
        .build();
  }

  private static String normalizeType(String type) {
    String normalized = ValidationAssert.trimToNull(type);
    return normalized == null ? "GENERAL" : normalized;
  }

  private static List<String> validateImageKeyList(List<String> imageKeyList) {
    if (imageKeyList == null) return List.of();
    if (imageKeyList.size() > MAX_IMAGE_COUNT) {
      throw new PostCustomException(PostExceptionCode.MAX_IMAGE_COUNT);
    }
    return List.copyOf(imageKeyList);
  }

  private static List<S3ObjectMeta> validateImages(List<S3ObjectMeta> images) {
    if (images == null) return List.of();
    if (images.size() > MAX_IMAGE_COUNT) {
      throw new IllegalArgumentException("images는 최대 " + MAX_IMAGE_COUNT + "개까지 사용할 수 있습니다.");
    }
    return List.copyOf(images);
  }
}
