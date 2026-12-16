package com.memecommerce.file.app.event.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.List;

@lombok.Getter
@lombok.EqualsAndHashCode
public final class SubmitMemeEmojiFinalWorkflow {
  private final String userSub;
  private final String memeEmojiId;
  private final List<Image> images;

  @lombok.Builder
  private SubmitMemeEmojiFinalWorkflow(String userSub, String memeEmojiId, List<Image> images) {
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.memeEmojiId = ValidationAssert.requireNonBlank("memeEmojiId", memeEmojiId);
    this.images = List.copyOf(images);
  }

  public static SubmitMemeEmojiFinalWorkflow of(
      String userSub, String memeEmojiId, List<Image> images) {
    return SubmitMemeEmojiFinalWorkflow.builder()
        .userSub(userSub)
        .memeEmojiId(memeEmojiId)
        .images(images)
        .build();
  }

  @lombok.Getter
  @lombok.EqualsAndHashCode
  public static final class Image {
    private final long size;
    private final String mimeType;
    private final String fileKey;
    private final String originalFilename;
    private final boolean primary;

    public Image(
        long size, String mimeType, String fileKey, String originalFilename, boolean primary) {
      this.size = size;
      this.mimeType = mimeType;
      this.fileKey = fileKey;
      this.originalFilename = originalFilename;
      this.primary = primary;
    }

    public static Image of(
        long size, String mimeType, String fileKey, String originalFilename, boolean primary) {
      return new Image(size, mimeType, fileKey, originalFilename, primary);
    }

    public long size() {
      return size;
    }

    public String mimeType() {
      return mimeType;
    }

    public String fileKey() {
      return fileKey;
    }

    public String originalFilename() {
      return originalFilename;
    }

    public boolean primary() {
      return primary;
    }
  }
}
