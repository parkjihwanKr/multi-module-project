package com.memecommerce.file.domain.policy;

import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import java.util.Locale;
import java.util.Set;

public final class FileUploadPolicy {
  private static final Set<String> IMAGE_MIME_TYPES =
      Set.of("image/jpeg", "image/png", "image/webp", "image/gif");
  private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");
  private static final Set<String> PDF_MIME_TYPES = Set.of(FileConstant.PDF_MIME_TYPE);
  private static final Set<String> PDF_EXTENSIONS = Set.of("pdf");

  private FileUploadPolicy() {}

  public static String validateAndNormalize(
      String type, String filename, String mimeType, long size) {
    if (EmojiArchiveUpload.TYPE.equals(type)) {
      return EmojiArchiveUpload.validate(filename, mimeType, size);
    }
    UploadRule rule = ruleFor(type);
    if (size < 1 || size > rule.maxSizeBytes()) {
      throw new FileCustomException(FileExceptionCode.FILE_TOO_LARGE);
    }

    String normalizedMimeType = normalizeMimeType(mimeType);
    String extension = KeyStrategy.extOf(filename);
    if (!rule.mimeTypes().contains(normalizedMimeType)
        || extension == null
        || !rule.extensions().contains(extension)) {
      throw new FileCustomException(FileExceptionCode.INVALID_FILE_META);
    }

    return normalizedMimeType;
  }

  private static UploadRule ruleFor(String type) {
    String normalizedType = type == null ? "" : type.trim().toLowerCase(Locale.ROOT);
    return switch (normalizedType) {
      case FileConstant.PRODUCT_IMAGE,
              FileConstant.POST_ASSET,
              FileConstant.PROFILE_IMAGE,
              FileConstant.EMOJI_DRAFT_IMAGE,
              FileConstant.EMOJI_PUBLIC_IMAGE,
              "emoji-image",
              FileConstant.MEME_EMOJI_IMAGE,
              FileConstant.PROMOTION_IMAGE ->
          new UploadRule(IMAGE_MIME_TYPES, IMAGE_EXTENSIONS, maxImageSize(normalizedType));
      case FileConstant.PRODUCT_CERT, FileConstant.ROLE_DOC ->
          new UploadRule(PDF_MIME_TYPES, PDF_EXTENSIONS, FileConstant.MAX_PRODUCT_CERT_BYTES);
      default -> throw new FileCustomException(FileExceptionCode.UNSUPPORTED_TYPE);
    };
  }

  private static long maxImageSize(String type) {
    return switch (type) {
      case FileConstant.PRODUCT_IMAGE -> FileConstant.MAX_PRODUCT_IMAGE_BYTES;
      case FileConstant.POST_ASSET -> FileConstant.MAX_POST_IMAGE_BYTES;
      case FileConstant.PROFILE_IMAGE -> FileConstant.MAX_PROFILE_IMAGE_BYTES;
      case FileConstant.MEME_EMOJI_IMAGE -> FileConstant.MAX_MEME_EMOJI_IMAGE_BYTES;
      case FileConstant.PROMOTION_IMAGE -> FileConstant.MAX_PRODUCT_IMAGE_BYTES;
      default -> FileConstant.MAX_EMOJI_IMAGE_BYTES;
    };
  }

  private static String normalizeMimeType(String mimeType) {
    if (mimeType == null || mimeType.isBlank()) {
      throw new FileCustomException(FileExceptionCode.INVALID_FILE_META);
    }
    return mimeType.trim().toLowerCase(Locale.ROOT);
  }

  private record UploadRule(Set<String> mimeTypes, Set<String> extensions, long maxSizeBytes) {}
}
