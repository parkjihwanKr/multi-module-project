package com.memecommerce.emoji.infra.export;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.exception.EmojiCustomException;
import com.memecommerce.emoji.domain.exception.EmojiExceptionCode;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.emoji.port.repository.EmojiQueryRepositoryV2;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiImageSummarySnapshot;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackImageSnapshot;
import com.memecommerce.emoji.port.usecase.snapshot.EmojiPackSnapshot;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiQueryOutboundPortImplV1 implements EmojiQueryOutboundPortV1 {
  private final EmojiQueryRepositoryV2 emojiQueryRepository;

  @Override
  public EmojiPackSnapshot getSnapshotById(String id){
    EmojiPack emojiPack = emojiQueryRepository.findById(id).orElseThrow(
        ()-> new EmojiCustomException(EmojiExceptionCode.NOT_FOUND));
    return EmojiPackSnapshot.from(emojiPack);
  }

  @Override
  public Map<String, EmojiPackSnapshot> getByIds(Set<String> ids) {
    return emojiQueryRepository.findByIds(ids).values().stream()
        .collect(Collectors.toMap(EmojiPack::getId, EmojiPackSnapshot::from));
  }

  @Override
  public EmojiPackImageSnapshot getImageSnapshotById(String id) {
    return getImageSnapshotsByIds(Set.of(id)).get(id);
  }

  @Override
  public Map<String, EmojiPackImageSnapshot> getImageSnapshotsByIds(Set<String> ids) {
    return emojiQueryRepository.findActivePacksByImageIds(ids).entrySet().stream()
        .collect(Collectors.toMap(
            Map.Entry::getKey,
            entry -> toImageSnapshot(entry.getValue(), entry.getKey())));
  }

  @Override
  public List<EmojiImageSummarySnapshot> getImageSummarySnapshotsByIds(List<String> ids) {
    if (ids == null || ids.isEmpty()) return List.of();

    Map<String, EmojiPackImageSnapshot> snapshots =
        getImageSnapshotsByIds(ids.stream()
            .filter(id -> id != null && !id.isBlank())
            .collect(Collectors.toSet()));

    return ids.stream()
        .map(snapshots::get)
        .filter(Objects::nonNull)
        .map(snapshot -> EmojiImageSummarySnapshot.of(
            snapshot.getId(),
            snapshot.getEmojiPackName(),
            snapshot.getImageKey()))
        .toList();
  }

  @Override
  public List<EmojiPackSnapshot> getSnapshotsByUpdatedAtIndex() {
    return null;
  }

  @Override
  public int getMyEmojiTotalCount(String ownerSub) {
    return emojiQueryRepository.getMyEmojiTotalCount(ownerSub);
  }

  private EmojiPackImageSnapshot toImageSnapshot(EmojiPack emojiPack, String imageId) {
    EmojiImageRef imageRef = emojiPack.getEmojiImageRefs().stream()
        .filter(ref -> imageId.equals(ref.getId()))
        .findFirst()
        .orElseThrow(() -> new EmojiCustomException(EmojiExceptionCode.NOT_FOUND_IMAGE_REF));

    return EmojiPackImageSnapshot.from(emojiPack, imageRef);
  }
}
