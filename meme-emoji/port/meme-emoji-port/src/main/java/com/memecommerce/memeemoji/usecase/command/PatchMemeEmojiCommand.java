package com.memecommerce.memeemoji.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchMemeEmojiCommand {

  private final String id;
  private final String ownerSub;
  private final String name;
  private final String description;
  private final String details;
  private final List<MemeEmojiImageRef> memeEmojiImageRefs;

  @Builder
  private PatchMemeEmojiCommand(
      String id,
      String ownerSub,
      String name,
      String description,
      String details,
      List<MemeEmojiImageRef> memeEmojiImageRefs) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.requireNonBlank("description", description);
    this.details = ValidationAssert.trimToNull(details);
    ValidationAssert.requireNonNull("memeEmojiImageRefs", memeEmojiImageRefs);
    if (memeEmojiImageRefs.isEmpty()) {
      throw new IllegalArgumentException("memeEmojiImageRefs must not be empty");
    }
    this.memeEmojiImageRefs = List.copyOf(memeEmojiImageRefs);
  }

  public static PatchMemeEmojiCommand of(
      String id,
      String ownerSub,
      String name,
      String description,
      String details,
      List<MemeEmojiImageRef> memeEmojiImageRefs) {
    return PatchMemeEmojiCommand.builder()
        .id(id)
        .ownerSub(ownerSub)
        .name(name)
        .description(description)
        .details(details)
        .memeEmojiImageRefs(memeEmojiImageRefs)
        .build();
  }
}
