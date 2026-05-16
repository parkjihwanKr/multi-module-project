package com.memecommerce.post.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.post.domain.entity.PostAccessLevel;
import com.memecommerce.post.port.usecase.request.CreatePostRequest;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreatePostCommand {
  private final String userSub;
  private final String title;
  private final String content;
  private final String type;
  private final List<String> imageKeyList;
  private final List<S3ObjectMeta> images;
  private final String representativeImageKey;
  private final PostAccessLevel accessLevel;
  private final boolean pinned;

  @Builder
  private CreatePostCommand(
      String userSub,
      String title,
      String content,
      String type,
      List<String> imageKeyList,
      List<S3ObjectMeta> images,
      String representativeImageKey,
      PostAccessLevel accessLevel,
      boolean pinned){
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.title = ValidationAssert.requireNonBlank("title", title);
    this.content = ValidationAssert.requireNonBlank("content", content);
    this.type = ValidationAssert.requireNonBlank("type", type);
    this.imageKeyList = imageKeyList == null ? List.of() : List.copyOf(imageKeyList);
    this.images = images == null ? List.of() : List.copyOf(images);
    this.representativeImageKey = ValidationAssert.trimToNull(representativeImageKey);
    this.accessLevel = accessLevel == null ? PostAccessLevel.PUBLIC : accessLevel;
    this.pinned = pinned;
  }

  public static CreatePostCommand from(
      CreatePostRequest request, PostAccessLevel postAccessLevel){
    return CreatePostCommand.builder()
        .userSub(request.getSub())
        .title(request.getTitle())
        .content(request.getContent())
        .type(request.getType())
        .imageKeyList(request.getImageKeyList())
        .images(request.getImages())
        .representativeImageKey(request.getRepresentativeImageKey())
        .accessLevel(postAccessLevel)
        .pinned(request.isPinned())
        .build();
  }

  public CreatePostCommand withImages(
      List<String> imageKeyList, String representativeImageKey) {
    return CreatePostCommand.builder()
        .userSub(userSub)
        .title(title)
        .content(content)
        .type(type)
        .imageKeyList(imageKeyList)
        .images(images)
        .representativeImageKey(representativeImageKey)
        .accessLevel(accessLevel)
        .pinned(pinned)
        .build();
  }
}
