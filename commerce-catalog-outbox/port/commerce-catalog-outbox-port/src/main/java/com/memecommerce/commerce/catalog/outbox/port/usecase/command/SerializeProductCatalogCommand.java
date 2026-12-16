package com.memecommerce.commerce.catalog.outbox.port.usecase.command;

import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class SerializeProductCatalogCommand {

  private final String id;
  private final String name;
  private final String description;
  private final String price;
  private final String category;
  private final List<String> color;
  private final List<String> size;
  private final String ownerSub;
  private final String ownerNickname;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> tags;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final String status;
  private final String createdAt;
  private final String saleStartAt;
  private final String saleEndAt;

  @Builder(toBuilder = true)
  private SerializeProductCatalogCommand(
      String id,
      String name,
      String description,
      String price,
      String category,
      List<String> color,
      List<String> size,
      String ownerSub,
      String ownerNickname,
      String coverImageKey,
      List<String> tags,
      boolean searchable,
      Long searchBoostScore,
      String status,
      String createdAt,
      String saleStartAt,
      String saleEndAt,
      List<String> imageKeyList
  ) {
    this.id = requireText("id", id);
    this.name = requireText("name", name);
    this.description = normalizeBlankToNull(description);
    this.status = requireText("status", status);
    boolean memeEmojiDraft = this.status.startsWith("DRAFT_") || "REVIEW_PENDING".equals(this.status);
    this.price = memeEmojiDraft ? normalizeBlankToNull(price) : requireText("price", price);
    this.category = normalizeBlankToNull(category);
    this.color = (color == null ? List.of() : List.copyOf(color));
    this.size = (size == null ? List.of() : List.copyOf(size));
    this.ownerSub = requireText("ownerSub", ownerSub);
    this.ownerNickname = requireText("ownerNickname", ownerNickname);
    this.coverImageKey = normalizeBlankToNull(coverImageKey);
    this.imageKeyList = normalizeList(imageKeyList);
    this.tags = normalizeList(tags);
    this.searchable = searchable;
    this.searchBoostScore = normalizeSearchBoostScore(searchBoostScore);
    this.createdAt = requireText("createdAt", createdAt);
    this.saleStartAt = memeEmojiDraft ? normalizeBlankToNull(saleStartAt) : requireText("saleStartAt", saleStartAt);
    this.saleEndAt = memeEmojiDraft ? normalizeBlankToNull(saleEndAt) : requireText("saleEndAt", saleEndAt);
  }

  public static SerializeProductCatalogCommand of(
      String id,
      String name,
      String description,
      String price,
      List<String> color,
      List<String> size,
      String ownerSub,
      String ownerNickname,
      String coverImageKey,
      List<String> tags,
      boolean searchable,
      Long searchBoostScore,
      String status,
      String createdAt,
      String saleStartAt,
      String saleEndAt
  ) {
    return SerializeProductCatalogCommand.builder()
        .id(id)
        .name(name)
        .description(description)
        .price(price)
        .category(null)
        .color(color)
        .size(size)
        .ownerSub(ownerSub)
        .ownerNickname(ownerNickname)
        .coverImageKey(coverImageKey)
        .tags(tags)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .status(status)
        .createdAt(createdAt)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .imageKeyList(List.of())
        .build();
  }

  public static SerializeProductCatalogCommand ofCatalog(
      String id,
      String name,
      String description,
      String price,
      String category,
      List<String> color,
      List<String> size,
      String ownerSub,
      String ownerNickname,
      String coverImageKey,
      List<String> tags,
      boolean searchable,
      Long searchBoostScore,
      String status,
      String createdAt,
      String saleStartAt,
      String saleEndAt
  ) {
    return SerializeProductCatalogCommand.builder()
        .id(id)
        .name(name)
        .description(description)
        .price(price)
        .category(category)
        .color(color)
        .size(size)
        .ownerSub(ownerSub)
        .ownerNickname(ownerNickname)
        .coverImageKey(coverImageKey)
        .tags(tags)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .status(status)
        .createdAt(createdAt)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .imageKeyList(List.of())
        .build();
  }

  /** 판매 정보가 아직 확정되지 않은 밈모지 초안용 payload다. */
  public static SerializeProductCatalogCommand ofMemeEmojiDraft(
      String id, String name, String description, String ownerSub, String ownerNickname,
      List<String> tags, String status, String createdAt) {
    return SerializeProductCatalogCommand.builder()
        .id(id).name(name).description(description).price(null).category(null).color(null).size(null)
        .ownerSub(ownerSub).ownerNickname(ownerNickname).coverImageKey(null).tags(tags)
        .searchable(false).searchBoostScore(0L).status(status).createdAt(createdAt)
        .saleStartAt(null).saleEndAt(null).imageKeyList(List.of())
        .build();
  }

  public static SerializeProductCatalogCommand withImageKeyList(
      SerializeProductCatalogCommand command,
      List<String> imageKeyList
  ) {
    return command.toBuilder()
        .imageKeyList(normalizeList(imageKeyList))
        .build();
  }

  public SerializeProductCatalogCommand approve(String approvedStatus) {
    return toBuilder()
        .status(approvedStatus)
        .build();
  }

  public SerializeProductCatalogCommand reject(String rejectedStatus) {
    return toBuilder()
        .status(rejectedStatus)
        .build();
  }

  public SerializeProductCatalogCommand softDelete(String softDeleteStatus){
    return toBuilder()
        .status(softDeleteStatus)
        .build();
  }

  public SerializeProductCatalogCommand restore(String restoreStatus){
    return toBuilder()
        .status(restoreStatus)
        .build();
  }

  private static String requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(
          fieldName + "은(는) 필수입니다."
      );
    }

    return value;
  }

  private static String normalizeBlankToNull(String value) {
    return value == null || value.isBlank()
        ? null
        : value;
  }

  private static List<String> normalizeList(List<String> values) {
    if (values == null || values.isEmpty()) return Collections.emptyList();

    return List.copyOf(values);
  }

  private static Long normalizeSearchBoostScore(Long searchBoostScore) {
    if (searchBoostScore == null) return 0L;

    if (searchBoostScore < 0L)
      throw new IllegalArgumentException("searchBoostScore는 0 이상이어야 합니다.");

    return searchBoostScore;
  }
}
