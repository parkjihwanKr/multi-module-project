package com.memecommerce.file.infra.event.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.memecommerce.file.domain.constant.FileConstant;
import com.memecommerce.file.domain.exception.FileCustomException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;

class EmojiArchiveReaderTest {
  private static final byte[] PNG = Base64.getDecoder().decode(
      "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+a5XcAAAAASUVORK5CYII=");

  @Test
  void opensTenImagesForBothWorkflows() throws IOException {
    byte[] archive = zip(10, "0.png", PNG);
    for (String type : new String[] {FileConstant.EMOJI_DRAFT_IMAGE, FileConstant.MEME_EMOJI_IMAGE}) {
      var images = EmojiArchiveReader.read(archive, type);
      assertEquals(10, images.size());
      assertEquals("0.png", images.get(0).name());
      assertEquals("image/png", images.get(0).contentType());
    }
  }

  @Test
  void rejectsWrongCountUnsafeNamesAndNonImageContent() throws IOException {
    for (byte[] archive : new byte[][] {
        zip(9, "0.png", PNG), zip(11, "0.png", PNG), zip(10, "../0.png", PNG),
        zip(10, "0.png", new byte[] {1, 2, 3})}) {
      assertThrows(FileCustomException.class,
          () -> EmojiArchiveReader.read(archive, FileConstant.EMOJI_DRAFT_IMAGE));
    }
  }

  @Test
  void appliesExistingPerImageLimitAfterDecompression() throws IOException {
    byte[] largeImage = new byte[(int) FileConstant.MAX_EMOJI_IMAGE_BYTES + 1];
    System.arraycopy(PNG, 0, largeImage, 0, PNG.length);
    byte[] archive = zip(10, "0.png", largeImage);
    assertThrows(FileCustomException.class,
        () -> EmojiArchiveReader.read(archive, FileConstant.EMOJI_DRAFT_IMAGE));
    assertEquals(10, EmojiArchiveReader.read(archive, FileConstant.MEME_EMOJI_IMAGE).size());
  }

  private static byte[] zip(int count, String firstName, byte[] firstContent) throws IOException {
    var bytes = new ByteArrayOutputStream();
    try (var zip = new ZipOutputStream(bytes)) {
      for (int i = 0; i < count; i++) {
        zip.putNextEntry(new ZipEntry(i == 0 ? firstName : i + ".png"));
        zip.write(i == 0 ? firstContent : PNG);
        zip.closeEntry();
      }
    }
    return bytes.toByteArray();
  }
}
