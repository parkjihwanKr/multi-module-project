package com.memecommerce.product.contract.usecase.response;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetProductResponse {
  private final String id;
  private final String name;
  private final String description;
  private final String price;
  private final String status;
  private final String categories;
  private final String color;
  private final String size;
  private final String ownerNickname;
  private final String createdAt;
  private final List<String> tags;
  private final List<String> certificatesToString;
  private final List<String> imageListToString;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final boolean certVisibility;
  private final long viewCount;

  @Builder
  private GetProductResponse(
      String id, String name, String description, String price, String status,
      String categories, String color, String size, String ownerNickname, String createdAt,
      List<String> tags, List<String> certificatesToString,
      List<String> imageListToString, String coverImageKey,
      List<String> imageKeyList, boolean certVisibility, long viewCount) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.price = price;
    this.status = status;
    this.categories = categories;
    this.color = color;
    this.size = size;
    this.ownerNickname = ownerNickname;
    this.createdAt = createdAt;
    this.tags = tags;
    this.certificatesToString = certificatesToString;
    this.imageListToString = imageListToString;
    this.coverImageKey = coverImageKey;
    this.imageKeyList = imageKeyList;
    this.certVisibility = certVisibility;
    this.viewCount = viewCount;
  }

  public static GetProductResponse ofOwner(
      String id, String name, String description, String price, String status,
      String categories, String color, String size, String ownerNickname, Instant createdAt,
      List<String> tags, List<String> certificateKeyList,
      List<String> imageKeyList, String coverImageKey,
      boolean certVisibility, long viewCount) {
    return GetProductResponse.builder()
        .id(id)
        .name(name)
        .description(description)
        .price(price)
        .status(status)
        .categories(categories)
        .color(color)
        .size(size)
        .ownerNickname(ownerNickname)
        .createdAt(toIsoInstantString(createdAt))
        .tags(tags)
        .imageKeyList(imageKeyList)
        .certificatesToString(certificateKeyList)
        .imageListToString(imageKeyList)
        .coverImageKey(coverImageKey)
        .certVisibility(certVisibility)
        .viewCount(viewCount)
        .build();
  }

  public static GetProductResponse ofPublic(
      String id, String name, String description, String price, String status,
      String categories, String color, String size, String ownerNickname, Instant createdAt,
      List<String> tags, List<String> imageKeyList, String coverImageKey, boolean certVisibility, long viewCount) {
    return GetProductResponse.builder()
        .id(id)
        .name(name)
        .description(description)
        .price(price)
        .status(status)
        .categories(categories)
        .color(color)
        .size(size)
        .ownerNickname(ownerNickname)
        .createdAt(toIsoInstantString(createdAt))
        .tags(tags)
        .imageKeyList(imageKeyList)
        .imageListToString(imageKeyList)
        .coverImageKey(coverImageKey)
        .certVisibility(certVisibility)
        .viewCount(viewCount)
        .build();
  }

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : DateTimeFormatter.ISO_INSTANT.format(instant);
  }
}
