package com.memecommerce.memeemoji.app.supoort;

import com.memecommerce.file.port.export.snapshot.FileSnapshot;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.contract.usecase.request.image.ImageOneRequest;
import java.time.Instant;
import java.util.List;

public final class MemeEmojiImageRefAssembler {
  private MemeEmojiImageRefAssembler() {}

  public static List<MemeEmojiImageRef> from(
      List<FileSnapshot> fileSnapshots,
      List<ImageOneRequest> imageRequests) {
    if (fileSnapshots == null || fileSnapshots.isEmpty()) {
      return List.of();
    }

    return fileSnapshots.stream()
        .map(fileSnapshot -> MemeEmojiImageRef.of(
            fileSnapshot.getId(),
            fileSnapshot.getBucket(),
            fileSnapshot.getKey(),
            fileSnapshot.getContentType(),
            fileSnapshot.getSize(),
            isPrimary(fileSnapshot, imageRequests),
            Instant.parse(fileSnapshot.getCreatedAt()),
            Instant.parse(fileSnapshot.getCreatedAt())))
        .toList();
  }

  private static boolean isPrimary(
      FileSnapshot fileSnapshot,
      List<ImageOneRequest> imageRequests) {
    if (fileSnapshot == null || fileSnapshot.getKey() == null) return false;

    return imageRequests != null
        && imageRequests.stream()
            .anyMatch(imageRequest -> imageRequest != null
                && imageRequest.isPrimary()
                && fileSnapshot.getKey().equals(imageRequest.getFileKey()));
  }
}
