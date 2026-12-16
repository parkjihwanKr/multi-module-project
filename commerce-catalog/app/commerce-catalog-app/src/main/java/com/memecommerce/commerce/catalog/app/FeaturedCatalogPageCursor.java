package com.memecommerce.commerce.catalog.app;

import static com.memecommerce.promotion.port.export.service.PromotionPlacementOutboundPortV1.PLACEMENT_LIMIT;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

record FeaturedCatalogPageCursor(String catalogCursor, List<String> featuredIds, int shownCount) {
  private static final String PREFIX = "featured.";
  private static final int MAX_LENGTH = 12_000;

  static FeaturedCatalogPageCursor decode(String cursor) {
    if (cursor == null || !cursor.startsWith(PREFIX)) {
      return new FeaturedCatalogPageCursor(cursor, List.of(), 0);
    }
    if (cursor.length() > MAX_LENGTH) throw new IllegalArgumentException("상품 목록 커서가 너무 깁니다.");
    try (var input = new DataInputStream(new ByteArrayInputStream(
        Base64.getUrlDecoder().decode(cursor.substring(PREFIX.length()))))) {
      String catalogCursor = input.readUTF();
      int shown = input.readUnsignedByte();
      int count = input.readUnsignedByte();
      if (count == 0 || count > PLACEMENT_LIMIT || shown > count) {
        throw new IllegalArgumentException("상품 목록 커서가 유효하지 않습니다.");
      }
      List<String> ids = new ArrayList<>(count);
      for (int index = 0; index < count; index++) ids.add(input.readUTF());
      if (input.available() != 0) throw new IllegalArgumentException("상품 목록 커서가 유효하지 않습니다.");
      return new FeaturedCatalogPageCursor(catalogCursor.isEmpty() ? null : catalogCursor, List.copyOf(ids), shown);
    } catch (IOException exception) {
      throw new IllegalArgumentException("상품 목록 커서가 유효하지 않습니다.", exception);
    }
  }

  String encode() {
    if (featuredIds.isEmpty()) return catalogCursor;
    try {
      var bytes = new ByteArrayOutputStream();
      try (var output = new DataOutputStream(bytes)) {
        output.writeUTF(catalogCursor == null ? "" : catalogCursor);
        output.writeByte(shownCount);
        output.writeByte(featuredIds.size());
        for (String id : featuredIds) output.writeUTF(id);
      }
      return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray());
    } catch (IOException exception) {
      throw new IllegalStateException("상품 목록 커서를 생성하지 못했습니다.", exception);
    }
  }
}
