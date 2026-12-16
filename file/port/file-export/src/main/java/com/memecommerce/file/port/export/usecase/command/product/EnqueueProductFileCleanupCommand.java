package com.memecommerce.file.port.export.usecase.command.product;

import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class EnqueueProductFileCleanupCommand {
  private final String userSub;
  private final List<String> pkList;
  private final List<String> skList;
  private final List<String> imageKeys;
  private final List<String> certificateKeys;
  private final String coverImageKey;

  @Builder
  private EnqueueProductFileCleanupCommand(
      String userSub,
      List<String> pkList,
      List<String> skList,
      List<String> imageKeys,
      List<String> certificateKeys,
      String coverImageKey) {
    this.userSub = userSub;
    this.pkList = pkList;
    this.skList = skList;
    this.imageKeys = imageKeys;
    this.certificateKeys = certificateKeys;
    this.coverImageKey = coverImageKey;
  }

  public boolean isEmpty() {
    return pkList == null || skList == null || pkList.isEmpty() || skList.isEmpty();
  }

  public static EnqueueProductFileCleanupCommand of(String userSub) {
    return EnqueueProductFileCleanupCommand.builder()
        .userSub(userSub)
        .pkList(Collections.emptyList())
        .skList(Collections.emptyList())
        .imageKeys(Collections.emptyList())
        .certificateKeys(Collections.emptyList())
        .build();
  }

  public static EnqueueProductFileCleanupCommand of(
      String userSub, List<String> pkList, List<String> skList) {
    return EnqueueProductFileCleanupCommand.builder()
        .userSub(userSub)
        .pkList(pkList)
        .skList(skList)
        .imageKeys(Collections.emptyList())
        .certificateKeys(Collections.emptyList())
        .build();
  }

  public static EnqueueProductFileCleanupCommand of(
      String userSub,
      List<String> pkList,
      List<String> skList,
      List<String> imageKeys,
      List<String> certificateKeys,
      String coverImageKey) {
    return EnqueueProductFileCleanupCommand.builder()
        .userSub(userSub)
        .pkList(pkList)
        .skList(skList)
        .imageKeys(imageKeys)
        .certificateKeys(certificateKeys)
        .coverImageKey(coverImageKey)
        .build();
  }
}
