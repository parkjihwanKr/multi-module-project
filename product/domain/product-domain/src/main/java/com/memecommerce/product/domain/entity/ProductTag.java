package com.memecommerce.product.domain.entity;

import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import lombok.Getter;

@Getter
public enum ProductTag {
  CUTE("CUTE", "귀여운"),
  LOVELY("LOVELY", "사랑스러운"),
  COZY("COZY", "포근한"),
  WARM("WARM", "따뜻한"),
  CALM("CALM", "차분한"),
  PEACEFUL("PEACEFUL", "평온한"),
  REFRESHING("REFRESHING", "산뜻한"),
  BRIGHT("BRIGHT", "밝은"),
  CHEERFUL("CHEERFUL", "경쾌한"),
  PLAYFUL("PLAYFUL", "유쾌한"),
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
  DYNAMIC("DYNAMIC", "활동적인"),
  ENERGETIC("ENERGETIC", "에너지 넘치는"),
  HUMOROUS("HUMOROUS", "익살스러운");

  private final String code;
  private final String label;

  ProductTag(String code, String label) {
    this.code = code;
    this.label = label;
  }

  public String getCode() {
    return code;
  }

  public String getLabel() {
    return label;
  }

  public static ProductTag fromCode(String code) {
    if (code == null || code.isBlank()) {
      throw new ProductCustomException(
          ProductExceptionCode.UNSUPPORTED_PRODUCT_TAG);
    }

    String normalizedCode = code.trim().toUpperCase(Locale.ROOT);

    return Arrays.stream(values())
        .filter(tag -> tag.code.equals(normalizedCode))
        .findFirst()
        .orElseThrow(
            () -> new ProductCustomException(
                ProductExceptionCode.UNSUPPORTED_PRODUCT_TAG));
  }

  public static List<ProductTag> listOf(List<String> codes) {
    if (codes == null || codes.isEmpty()) {
      return List.of();
    }

    return codes.stream()
        .filter(Objects::nonNull)
        .map(String::trim)
        .filter(code -> !code.isBlank())
        .map(ProductTag::fromCode)
        .distinct()
        .toList();
  }
}