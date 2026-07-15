package com.memecommerce.common.domain.catalog;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public enum CatalogTag {
  DAILY("DAILY", "데일리"),
  HOODIE("HOODIE", "후드"),
  TOP("TOP", "상의"),
  BOTTOM("BOTTOM", "하의"),
  OUTER("OUTER", "아우터"),
  SHOES("SHOES", "신발"),
  BAG("BAG", "가방"),
  ACCESSORY("ACCESSORY", "액세서리"),
  DIGITAL("DIGITAL", "디지털"),
  INTERIOR("INTERIOR", "인테리어"),
  GIFT("GIFT", "선물"),
  LIMITED("LIMITED", "한정판"),
  POPULAR("POPULAR", "인기"),
  NEW("NEW", "신상품"),
  CUTE("CUTE", "귀여운"),
  LOVELY("LOVELY", "사랑스러운"),
  COZY("COZY", "포근한"),
  WARM("WARM", "따뜻한"),
  CALM("CALM", "차분한"),
  PEACEFUL("PEACEFUL", "평온한"),
  REFRESHING("REFRESHING", "상쾌한"),
  BRIGHT("BRIGHT", "밝은"),
  CHEERFUL("CHEERFUL", "경쾌한"),
  PLAYFUL("PLAYFUL", "장난스러운"),
  FUNNY("FUNNY", "재미있는"),
  UNIQUE("UNIQUE", "독특한"),
  TRENDY("TRENDY", "트렌디한"),
  HIP("HIP", "힙한"),
  RETRO("RETRO", "레트로한"),
  VINTAGE("VINTAGE", "빈티지한"),
  MODERN("MODERN", "모던한"),
  MINIMAL("MINIMAL", "미니멀한"),
  NATURAL("NATURAL", "자연스러운"),
  DREAMY("DREAMY", "몽환적인"),
  EMOTIONAL("EMOTIONAL", "감성적인"),
  ROMANTIC("ROMANTIC", "로맨틱한"),
  ELEGANT("ELEGANT", "우아한"),
  LUXURIOUS("LUXURIOUS", "고급스러운"),
  CHIC("CHIC", "시크한"),
  COOL("COOL", "쿨한"),
  BOLD("BOLD", "강렬한"),
  DYNAMIC("DYNAMIC", "역동적인"),
  ENERGETIC("ENERGETIC", "에너지 넘치는"),
  HUMOROUS("HUMOROUS", "유머러스한");

  private final String code;
  private final String label;

  CatalogTag(String code, String label) {
    this.code = code;
    this.label = label;
  }

  public String getCode() {
    return code;
  }

  public String getLabel() {
    return label;
  }

  public static CatalogTag fromCode(String code) {
    if (code == null || code.isBlank()) {
      throw new IllegalArgumentException("Unsupported catalog tag: " + code);
    }

    String normalizedCode = code.trim().toUpperCase(Locale.ROOT);
    return Arrays.stream(values())
        .filter(tag -> tag.code.equals(normalizedCode))
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("Unsupported catalog tag: " + code));
  }

  public static List<CatalogTag> listOf(List<String> codes) {
    if (codes == null || codes.isEmpty()) {
      return List.of();
    }

    return codes.stream()
        .filter(Objects::nonNull)
        .map(String::trim)
        .filter(code -> !code.isBlank())
        .map(CatalogTag::fromCode)
        .distinct()
        .toList();
  }
}
