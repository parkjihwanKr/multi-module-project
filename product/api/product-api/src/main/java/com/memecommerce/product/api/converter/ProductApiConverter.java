package com.memecommerce.product.api.converter;

import com.memecommerce.common.types.StoredFileRef;
import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.converter.ProductUpdateSpec;
import com.memecommerce.product.domain.entity.Product.FileRef;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public final class ProductApiConverter {
  private ProductApiConverter(){}

  public static List<FileRef> toFileRefList(
      List<StoredFileRef> storedFileRefs, String userSub, String type){
    return storedFileRefs.stream().map(
        storedFileRef -> toFileRef(
            storedFileRef.getFileId(), userSub, type)).toList();
  }

  public static FileRef toFileRef(
      String fileId, String userSub, String type){
    return FileRef.Builder.builder()
        .filePk(userSub)
        .fileSk(fileId)
        .type(type)
        .build();
  }

  public static ProductCreateSpec toCreateSpec(
      String userSub, String ownerNickname, String name, String description,
      long quantity, String coverImageKey, List<String> imageKeyList,
      List<String> certificateKeyList, long price, List<FileRef> fileRefs){
    return ProductCreateSpec.builder()
        .userSub(userSub)
        .ownerNickname(ownerNickname)
        .name(name)
        .description(description)
        .quantity(quantity)
        .price(price)
        .coverImageKey(coverImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .fileRefs(fileRefs)
        .build();
  }

  public static ProductUpdateSpec toUpdateSpec(
      String productId, String userSub, String name, String description,
      Long quantity, String coverImageKey, List<String> imageKeyList,
      List<String> certificateKeyList, Long price,
      List<FileRef> newFileRefs, Boolean isCertVisibility) {
    // 1) 문자열 정규화
    String normName = normalizeText(name);
    String normDesc = normalizeText(description);

    // 2) 리스트 정규화(순서 보존 + dedup + 공백 제거)
    List<String> images = normalizeKeys(imageKeyList);
    List<String> certs  = normalizeKeys(certificateKeyList);

    // 3) cover 정책
    String normCover = normalizeCover(coverImageKey, images);

    // 4) 안전한 상한선 (필요시 조정)
    images = clamp(images, 0, 20);
    certs  = clamp(certs,  0, 20);

    // 5) 신규 FileRef 정규화 (null → [], 중복 제거)
    List<FileRef> normNewRefs = normalizeFileRefs(newFileRefs);

    // 6) 수치형 검증(널은 "미변경" 의미. 값이 있으면 검증)
    if (quantity != null && quantity < 0) {
      throw new IllegalArgumentException("quantity must be >= 0");
    }
    if (price != null && price < 0) {
      throw new IllegalArgumentException("price must be >= 0");
    }

    // 7) 필수 키 검증
    if (productId == null || productId.isBlank()) {
      throw new IllegalArgumentException("productId is required");
    }
    if (userSub == null || userSub.isBlank()) {
      throw new IllegalArgumentException("userSub is required");
    }

    // 8) 스펙 빌드: null 값은 "미변경" 의미, 서비스에서 기존값 유지
    return ProductUpdateSpec.builder()
        .id(productId)
        .userSub(userSub)
        .name(normName)
        .description(normDesc)
        .quantity(quantity)
        .price(price)
        .coverImageKey(normCover)
        .imageKeyList(images)
        .certificateKeyList(certs)
        .fileRefs(normNewRefs)
        .isCertVisibility(isCertVisibility)
        .build();
  }

  private static String normalizeText(String s) {
    if (s == null) return null;
    String t = s.trim();
    return t.isEmpty() ? null : t;
  }

  private static List<String> normalizeKeys(List<String> in) {
    if (in == null) return List.of();
    LinkedHashSet<String> set = new LinkedHashSet<>();
    for (String k : in) {
      if (k == null) continue;
      String t = k.trim();
      if (!t.isEmpty()) set.add(t);
    }
    return new ArrayList<>(set);
  }

  private static List<FileRef> normalizeFileRefs(List<FileRef> in) {
    if (in == null) return List.of();
    // FileRef equals/hashCode가 정의되어 있다면 Set으로 dedup 가능
    LinkedHashSet<FileRef> set = new LinkedHashSet<>();
    for (FileRef r : in) {
      if (r != null) set.add(r);
    }
    return new ArrayList<>(set);
  }

  private static String normalizeCover(String cover, List<String> images) {
    String c = normalizeText(cover);
    if (c != null) {
      // cover가 존재하되 목록에 없으면 맨 앞에 추가
      if (!images.contains(c)) {
        ArrayList<String> tmp = new ArrayList<>();
        tmp.add(c);
        tmp.addAll(images);
        images.clear();
        images.addAll(tmp);
      }
      return c;
    }
    // cover 없고 이미지가 있다면 첫 번째를 커버로
    if (!images.isEmpty()) return images.get(0);
    return null;
  }

  private static List<String> clamp(List<String> xs, int min, int max) {
    if (xs.size() <= max) return xs;
    return new ArrayList<>(xs.subList(0, max));
  }
}
