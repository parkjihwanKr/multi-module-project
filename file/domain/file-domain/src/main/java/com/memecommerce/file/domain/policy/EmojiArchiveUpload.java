package com.memecommerce.file.domain.policy;

import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import java.util.Locale;

public final class EmojiArchiveUpload {
  public static final String TYPE = "emoji-image-archive";
  public static final String PREFIX = "private/emoji-archives/";
  public static final int IMAGE_COUNT = 10;
  public static final int MAX_BYTES = 10 * 1024 * 1024;

  private EmojiArchiveUpload() {}

  public static String validate(String filename, String mimeType, long size) {
    String mime = mimeType == null ? "" : mimeType.trim().toLowerCase(Locale.ROOT);
    if (size < 1 || size > MAX_BYTES || !"zip".equals(KeyStrategy.extOf(filename))
        || !("application/zip".equals(mime) || "application/x-zip-compressed".equals(mime))) {
      throw FileCustomException.invalidArgument("이모지 ZIP은 최대 10 MiB의 .zip 파일이어야 합니다.");
    }
    return "application/zip";
  }

  public static String newKey(String pubId) {
    return PREFIX + pubId + "/" + KeyStrategy.randName("zip");
  }

  public static boolean isArchiveKey(String key) {
    return key != null && key.startsWith(PREFIX) && key.endsWith(".zip");
  }

  public static String imageKey(String coverKey, int index) {
    return coverKey + ".items/" + index;
  }
}
