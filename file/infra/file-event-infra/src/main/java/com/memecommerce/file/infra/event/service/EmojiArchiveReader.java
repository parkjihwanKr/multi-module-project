package com.memecommerce.file.infra.event.service;

import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.key.strategy.KeyStrategy;
import com.memecommerce.file.domain.policy.EmojiArchiveUpload;
import com.memecommerce.file.domain.policy.FileUploadPolicy;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.CRC32;
import java.util.zip.ZipFile;

final class EmojiArchiveReader {
  private EmojiArchiveReader() {}

  record Image(String name, String contentType, byte[] bytes) {}

  static List<Image> read(byte[] archive, String imageType) {
    if (archive.length == 0 || archive.length > EmojiArchiveUpload.MAX_BYTES) {
      throw FileCustomException.invalidArgument("이모지 ZIP은 최대 10 MiB까지 업로드할 수 있습니다.");
    }
    int maxImageSize = (int) (FileConstant.MEME_EMOJI_IMAGE.equals(imageType)
        ? FileConstant.MAX_MEME_EMOJI_IMAGE_BYTES : FileConstant.MAX_EMOJI_IMAGE_BYTES);
    try {
      Path file = Files.createTempFile("emoji-archive-", ".zip");
      try {
        Files.write(file, archive);
        try (var zip = new ZipFile(file.toFile())) {
          if (zip.size() != EmojiArchiveUpload.IMAGE_COUNT) {
            throw FileCustomException.invalidArgument("ZIP 최상위에 이미지 파일을 정확히 10개 넣어 주세요.");
          }
          Set<String> names = new HashSet<>();
          List<Image> images = new ArrayList<>(zip.size());
          var entries = zip.entries();
          while (entries.hasMoreElements()) {
            var entry = entries.nextElement();
            String name = entry.getName();
            if (entry.isDirectory() || name.indexOf('/') >= 0 || name.indexOf('\\') >= 0
                || name.indexOf(':') >= 0 || name.length() > 255
                || name.chars().anyMatch(Character::isISOControl)
                || !names.add(name.toLowerCase(Locale.ROOT))) {
              throw FileCustomException.invalidArgument("ZIP에는 이름이 서로 다른 이미지 파일만 넣어 주세요.");
            }
            if (entry.getSize() < 1 || entry.getSize() > maxImageSize) {
              throw FileCustomException.invalidArgument("ZIP 내부 이미지의 크기 제한을 확인해 주세요.");
            }
            try (var stream = zip.getInputStream(entry)) {
              byte[] bytes = stream.readNBytes(maxImageSize + 1);
              CRC32 crc = new CRC32();
              crc.update(bytes);
              if (bytes.length != entry.getSize() || crc.getValue() != entry.getCrc()) {
                throw FileCustomException.invalidArgument("ZIP 내부 이미지가 손상되었습니다.");
              }
              String contentType = contentType(name, bytes);
              FileUploadPolicy.validateAndNormalize(imageType, name, contentType, bytes.length);
              images.add(new Image(name, contentType, bytes));
            }
          }
          return List.copyOf(images);
        }
      } finally {
        Files.deleteIfExists(file);
      }
    } catch (IOException | IllegalArgumentException exception) {
      throw FileCustomException.invalidArgument("이모지 ZIP을 읽을 수 없습니다.", exception);
    }
  }

  private static String contentType(String name, byte[] bytes) {
    String extension = KeyStrategy.extOf(name);
    if (extension != null) {
      switch (extension) {
        case "png":
          if (matches(bytes, 0, 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)) return "image/png";
          break;
        case "jpg", "jpeg":
          if (matches(bytes, 0, 0xff, 0xd8, 0xff)) return "image/jpeg";
          break;
        case "gif":
          if (matches(bytes, 0, 0x47, 0x49, 0x46, 0x38)
              && (matches(bytes, 4, 0x37, 0x61) || matches(bytes, 4, 0x39, 0x61))) return "image/gif";
          break;
        case "webp":
          if (matches(bytes, 0, 0x52, 0x49, 0x46, 0x46)
              && matches(bytes, 8, 0x57, 0x45, 0x42, 0x50)) return "image/webp";
          break;
        default:
          break;
      }
    }
    throw FileCustomException.invalidArgument("ZIP의 각 파일은 PNG, JPG, WebP 또는 GIF 이미지여야 합니다.");
  }

  private static boolean matches(byte[] bytes, int offset, int... signature) {
    if (bytes.length < offset + signature.length) return false;
    for (int i = 0; i < signature.length; i++) {
      if (Byte.toUnsignedInt(bytes[offset + i]) != signature[i]) return false;
    }
    return true;
  }
}
