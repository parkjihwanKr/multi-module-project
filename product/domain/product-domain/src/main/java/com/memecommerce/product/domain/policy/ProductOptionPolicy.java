package com.memecommerce.product.domain.policy;

import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductColor;
import com.memecommerce.product.domain.entity.ProductSize;
import com.memecommerce.product.domain.exception.ProductCustomException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** 카테고리별 옵션 사용 여부와 허용 규격을 하나의 불변 정책으로 관리한다. */
public final class ProductOptionPolicy {
  public enum SizeKind { CLOTHING, SHOES, WAIST, RING, LENGTH, DIMENSIONS, PAPER }

  private static final Map<ProductCategory, ProductOptionPolicy> POLICIES = policies();
  private final OptionUsage colorUsage;
  private final OptionUsage sizeUsage;
  private final List<ProductColor> allowedColors;
  private final List<ProductSize> allowedSizes;
  private final List<SizeKind> allowedSizeKinds;

  private ProductOptionPolicy(OptionUsage colorUsage, OptionUsage sizeUsage,
      List<ProductSize> allowedSizes, List<SizeKind> allowedSizeKinds) {
    this.colorUsage = Objects.requireNonNull(colorUsage);
    this.sizeUsage = Objects.requireNonNull(sizeUsage);
    this.allowedColors = colorUsage == OptionUsage.NOT_APPLICABLE ? List.of()
        : java.util.Arrays.stream(ProductColor.values()).filter(c -> c != ProductColor.DEFAULT).toList();
    this.allowedSizes = List.copyOf(allowedSizes);
    this.allowedSizeKinds = List.copyOf(allowedSizeKinds);
  }

  public static ProductOptionPolicy forCategory(ProductCategory category) {
    if (category == null || category == ProductCategory.ALL)
      throw ProductCustomException.invalidArgument("상품 카테고리를 선택해 주세요.");
    return POLICIES.get(category);
  }

  public OptionUsage getColorUsage() { return colorUsage; }
  public OptionUsage getSizeUsage() { return sizeUsage; }
  public List<ProductColor> getAllowedColors() { return allowedColors; }
  public List<ProductSize> getAllowedSizes() { return allowedSizes; }
  public List<SizeKind> getAllowedSizeKinds() { return allowedSizeKinds; }

  public Selection normalize(List<String> colors, List<String> sizes) {
    List<ProductColor> selectedColors = ProductColor.fromCodes(colors);
    List<ProductSize> selectedSizes = ProductSize.fromCodes(sizes);
    if (selectedColors.isEmpty() && colorUsage != OptionUsage.REQUIRED)
      selectedColors = List.of(ProductColor.DEFAULT);
    if (selectedSizes.isEmpty() && sizeUsage != OptionUsage.REQUIRED)
      selectedSizes = List.of(ProductSize.ONE_SIZE);
    if (selectedColors.isEmpty() || selectedSizes.isEmpty())
      throw ProductCustomException.invalidArgument("필수 색상 또는 사이즈를 하나 이상 선택해 주세요.");
    if (selectedColors.stream().distinct().count() != selectedColors.size()
        || selectedSizes.stream().distinct().count() != selectedSizes.size())
      throw ProductCustomException.invalidArgument("색상과 사이즈는 중복 선택할 수 없습니다.");
    if (selectedColors.contains(ProductColor.DEFAULT)) {
      if (colorUsage == OptionUsage.REQUIRED || selectedColors.size() != 1)
        throw ProductCustomException.invalidArgument("기본 색상은 다른 색상과 함께 선택할 수 없습니다.");
    } else if (colorUsage == OptionUsage.NOT_APPLICABLE || !allowedColors.containsAll(selectedColors)) {
      throw ProductCustomException.invalidArgument("해당 카테고리에서 사용할 수 없는 색상입니다.");
    }
    if (selectedSizes.contains(ProductSize.ONE_SIZE)) {
      if (sizeUsage == OptionUsage.REQUIRED || selectedSizes.size() != 1)
        throw ProductCustomException.invalidArgument("기본 사이즈는 다른 사이즈와 함께 선택할 수 없습니다.");
    } else if (sizeUsage == OptionUsage.NOT_APPLICABLE
        || selectedSizes.stream().anyMatch(size -> !allowsSize(size))) {
      throw ProductCustomException.invalidArgument("해당 카테고리에서 사용할 수 없는 사이즈입니다.");
    }
    // 하의의 문자 규격과 허리 인치 규격을 하나의 상품에서 혼용하지 않는다.
    if (sizeUsage == OptionUsage.REQUIRED && allowedSizeKinds.contains(SizeKind.WAIST)
        && selectedSizes.stream().anyMatch(s -> s.getCode().startsWith("WAIST_"))
        && selectedSizes.stream().anyMatch(s -> !s.getCode().startsWith("WAIST_")))
      throw ProductCustomException.invalidArgument("하의 사이즈는 의류 규격과 허리 인치 규격 중 하나만 사용해 주세요.");
    return new Selection(selectedColors.stream().map(ProductColor::getCode).toList(),
        selectedSizes.stream().map(ProductSize::getCode).toList());
  }

  private boolean allowsSize(ProductSize size) {
    String code = size.getCode();
    return allowedSizes.contains(size)
        || (allowedSizeKinds.contains(SizeKind.WAIST) && code.startsWith("WAIST_"))
        || (allowedSizeKinds.contains(SizeKind.RING) && code.startsWith("RING_"))
        || (allowedSizeKinds.contains(SizeKind.LENGTH) && code.startsWith("LENGTH_"))
        || (allowedSizeKinds.contains(SizeKind.DIMENSIONS) && code.startsWith("DIMENSIONS_"));
  }

  public record Selection(List<String> colors, List<String> sizes) {
    public Selection { colors = List.copyOf(colors); sizes = List.copyOf(sizes); }
  }

  private static Map<ProductCategory, ProductOptionPolicy> policies() {
    var map = new EnumMap<ProductCategory, ProductOptionPolicy>(ProductCategory.class);
    List<ProductSize> clothing = List.of(ProductSize.XS, ProductSize.S, ProductSize.M,
        ProductSize.L, ProductSize.XL, ProductSize.XXL, ProductSize.FREE);
    // 기존 대분류 상품과 큐에 남은 payload는 기존 옵션을 유지한다.
    var legacy = new ProductOptionPolicy(OptionUsage.OPTIONAL, OptionUsage.OPTIONAL,
        List.of(ProductSize.values()), List.of(SizeKind.WAIST, SizeKind.RING, SizeKind.LENGTH, SizeKind.DIMENSIONS));
    for (ProductCategory category : ProductCategory.values()) map.put(category, legacy);
    var apparel = new ProductOptionPolicy(OptionUsage.OPTIONAL, OptionUsage.REQUIRED,
        clothing, List.of(SizeKind.CLOTHING));
    for (ProductCategory category : List.of(ProductCategory.HOODIE, ProductCategory.TOP, ProductCategory.OUTER))
      map.put(category, apparel);
    map.put(ProductCategory.BOTTOM, new ProductOptionPolicy(OptionUsage.OPTIONAL, OptionUsage.REQUIRED,
        clothing, List.of(SizeKind.CLOTHING, SizeKind.WAIST)));
    var shoes = new ArrayList<ProductSize>();
    for (int size = 230; size <= 300; size += 5) shoes.add(ProductSize.from(Integer.toString(size)));
    map.put(ProductCategory.SHOES, new ProductOptionPolicy(OptionUsage.OPTIONAL, OptionUsage.REQUIRED,
        shoes, List.of(SizeKind.SHOES)));
    map.put(ProductCategory.BAG, new ProductOptionPolicy(OptionUsage.OPTIONAL, OptionUsage.OPTIONAL,
        List.of(), List.of(SizeKind.DIMENSIONS)));
    map.put(ProductCategory.ACCESSORY, new ProductOptionPolicy(OptionUsage.OPTIONAL, OptionUsage.OPTIONAL,
        List.of(), List.of(SizeKind.RING, SizeKind.LENGTH)));
    map.put(ProductCategory.ELECTRONICS, new ProductOptionPolicy(OptionUsage.OPTIONAL,
        OptionUsage.NOT_APPLICABLE, List.of(), List.of()));
    map.put(ProductCategory.FURNITURE, new ProductOptionPolicy(OptionUsage.OPTIONAL, OptionUsage.OPTIONAL,
        List.of(), List.of(SizeKind.DIMENSIONS)));
    map.put(ProductCategory.STATIONERY, new ProductOptionPolicy(OptionUsage.OPTIONAL, OptionUsage.OPTIONAL,
        List.of(ProductSize.A4, ProductSize.A5, ProductSize.B5), List.of(SizeKind.PAPER)));
    // 도서 표지 색상 선택 판매는 허용하되 기본값은 색상 미사용이다.
    map.put(ProductCategory.BOOK, new ProductOptionPolicy(OptionUsage.OPTIONAL,
        OptionUsage.NOT_APPLICABLE, List.of(), List.of()));
    map.put(ProductCategory.TOY, new ProductOptionPolicy(OptionUsage.OPTIONAL, OptionUsage.OPTIONAL,
        List.of(), List.of(SizeKind.DIMENSIONS)));
    map.put(ProductCategory.DIGITAL, new ProductOptionPolicy(OptionUsage.NOT_APPLICABLE,
        OptionUsage.NOT_APPLICABLE, List.of(), List.of()));
    return Collections.unmodifiableMap(map);
  }
}
