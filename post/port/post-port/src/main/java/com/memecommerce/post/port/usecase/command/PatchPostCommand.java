package com.memecommerce.post.port.usecase.command;

import com.memecommerce.post.domain.entity.PostAccessLevel;
import com.memecommerce.post.port.usecase.request.PatchPostImageRequest;
import com.memecommerce.post.port.usecase.request.PatchPostRequest;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class PatchPostCommand {
  private final String id;
  private final String userSub;
  private final String title;
  private final String content;
  private final String type;
  private final PostAccessLevel accessLevel;
  private final List<String> imageKeyList;
  private final String representativeImageKey;
  private final Boolean pinned;

  @Builder
  private PatchPostCommand(
      String id, String userSub, String title,
      String content, String type, PostAccessLevel accessLevel,
      List<String> imageKeyList, String representativeImageKey, Boolean pinned) {
    this.id = id;
    this.userSub = userSub;
    this.title = title;
    this.content = content;
    this.type = type;
    this.accessLevel = accessLevel;
    this.imageKeyList = imageKeyList == null ? null : List.copyOf(imageKeyList);
    this.representativeImageKey = representativeImageKey;
    this.pinned = pinned;
  }

  public static PatchPostCommand from(
      PatchPostRequest request,
      PostAccessLevel accessLevel,
      List<String> imageKeyList,
      String representativeImageKey) {
    return PatchPostCommand.builder()
        .id(request.getId())
        .userSub(request.getSub())
        .title(request.getTitle())
        .content(request.getContent())
        .type(request.getType())
        .accessLevel(accessLevel)
        .imageKeyList(imageKeyList)
        .representativeImageKey(representativeImageKey)
        .pinned(request.getPinned())
        .build();
  }

  public static PatchPostCommand from(
      PatchPostImageRequest request,
      List<String> imageKeyList,
      String representativeImageKey) {
    return PatchPostCommand.builder()
        .id(request.getId())
        .userSub(request.getSub())
        .imageKeyList(imageKeyList)
        .representativeImageKey(representativeImageKey)
        .build();
  }
}
