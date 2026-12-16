package com.memecommerce.memeemoji.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.time.Instant;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiApprovalActor;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import com.memecommerce.memeemoji.port.usecase.support.MemeEmojiAssert;
import java.math.BigDecimal;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ApproveMemeEmojiFinalCommand {
  private final String id;
  private final MemeEmojiApprovalActor actor;
  private final MemeEmojiPackStatus fromStatus;
  private final MemeEmojiPackStatus toStatus;
  private final List<MemeEmojiImageRef> memeEmojiImageRefs;
  private final String name;
  private final String description;
  private final BigDecimal price;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final List<CatalogTag> tags;

  @Builder
  private ApproveMemeEmojiFinalCommand(
      String id,
      MemeEmojiApprovalActor actor,
      MemeEmojiPackStatus fromStatus,
      MemeEmojiPackStatus toStatus,
      List<MemeEmojiImageRef> memeEmojiImageRefs, String name, String description, BigDecimal price,
      Instant saleStartAt, Instant saleEndAt, List<CatalogTag> tags) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.actor = ValidationAssert.requireNonNull("actor", actor);
    this.fromStatus = ValidationAssert.requireNonNull("fromStatus", fromStatus);
    this.toStatus = ValidationAssert.requireNonNull("toStatus", toStatus);
    this.memeEmojiImageRefs = MemeEmojiAssert.requireFinalImageRefs(memeEmojiImageRefs);
    this.name = name;
    this.description = description;
    this.price = price;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
    this.tags = tags;
  }

  public static ApproveMemeEmojiFinalCommand of(
      String id,
      MemeEmojiApprovalActor actor,
      MemeEmojiPackStatus fromStatus,
      MemeEmojiPackStatus toStatus,
      List<MemeEmojiImageRef> memeEmojiImageRefs) {
    return ApproveMemeEmojiFinalCommand.builder()
        .id(id)
        .actor(actor)
        .fromStatus(fromStatus)
        .toStatus(toStatus)
        .memeEmojiImageRefs(memeEmojiImageRefs)
        .build();
  }

  public static ApproveMemeEmojiFinalCommand ofRequester(
      String id, MemeEmojiPackStatus fromStatus, MemeEmojiPackStatus toStatus,
      List<MemeEmojiImageRef> memeEmojiImageRefs, String name, String description,
      Instant saleStartAt, Instant saleEndAt, BigDecimal price, List<CatalogTag> tags) {
    ValidationAssert.requireNonBlank("name", name);
    ValidationAssert.requireNonBlank("description", description);
    ValidationAssert.requireNonNull("saleStartAt", saleStartAt);
    ValidationAssert.requireNonNull("saleEndAt", saleEndAt);
    ValidationAssert.requireNonNull("price", price);
    if (price.signum() < 0) {
      throw new IllegalArgumentException("price는 0 이상이어야 합니다.");
    }
    ValidationAssert.requireNonNull("tags", tags);
    return ApproveMemeEmojiFinalCommand.builder()
        .id(id).actor(MemeEmojiApprovalActor.OWNER).fromStatus(fromStatus).toStatus(toStatus)
        .memeEmojiImageRefs(memeEmojiImageRefs).name(name).description(description)
        .saleStartAt(saleStartAt).saleEndAt(saleEndAt).price(price).tags(List.copyOf(tags)).build();
  }

  public boolean hasProductMetadata() {
    return name != null;
  }

}
