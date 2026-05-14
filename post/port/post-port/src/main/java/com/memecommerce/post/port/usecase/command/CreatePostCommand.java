package com.memecommerce.post.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.S3ObjectMeta;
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
  private final boolean pinned;

  @Builder
  private CreatePostCommand(
      String userSub,
      String title,
      String content,
      String type,
      List<String> imageKeyList,
      List<S3ObjectMeta> images,
      boolean pinned){
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.title = ValidationAssert.requireNonBlank("title", title);
    this.content = ValidationAssert.requireNonBlank("content", content);
    this.type = ValidationAssert.requireNonBlank("type", type);
    this.imageKeyList = imageKeyList == null ? List.of() : List.copyOf(imageKeyList);
    this.images = images == null ? List.of() : List.copyOf(images);
    this.pinned = pinned;
  }

  public static CreatePostCommand from(CreatePostRequest request){
    return CreatePostCommand.builder()
        .userSub(request.getSub())
        .title(request.getTitle())
        .content(request.getContent())
        .type(request.getType())
        .imageKeyList(request.getImageKeyList())
        .images(request.getImages())
        .pinned(request.isPinned())
        .build();
  }

  public CreatePostCommand withImageKeyList(List<String> imageKeyList) {
    return CreatePostCommand.builder()
        .userSub(userSub)
        .title(title)
        .content(content)
        .type(type)
        .imageKeyList(imageKeyList)
        .images(images)
        .pinned(pinned)
        .build();
  }
}
