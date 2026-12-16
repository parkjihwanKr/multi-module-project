package com.memecommerce.commerce.catalog.domain.entity;

import java.util.Arrays;
import lombok.Getter;

@Getter
public enum CommerceCatalogCategory {
  ALL(""),
  DIGITAL("DIGITAL"),
  INTERIOR("INTERIOR"),
  FOOD("FOOD"),
  OFFICE("OFFICE"),
  GOODS("GOODS"),
  LIFE("LIFE"),
  FASHION("FASHION"),
  BEAUTY("BEAUTY"),
  ACCESSORY("ACCESSORY"),
  ELECTRONICS("ELECTRONICS"),
  KITCHEN("KITCHEN"),
  FURNITURE("FURNITURE"),
  PET("PET"),
  SPORTS("SPORTS"),
  HOBBY("HOBBY"),
  STATIONERY("STATIONERY"),
  BOOK("BOOK"),
  TOY("TOY"),
  BABY("BABY"),
  TRAVEL("TRAVEL"),
  HEALTH("HEALTH"),
  AUTOMOTIVE("AUTOMOTIVE"),
  GIFT("GIFT"),
  CUSTOM("CUSTOM"),
  ETC("ETC"),
  HOODIE("HOODIE"),
  TOP("TOP"),
  BOTTOM("BOTTOM"),
  OUTER("OUTER"),
  SHOES("SHOES"),
  BAG("BAG");

  private final String code;

  CommerceCatalogCategory(String code) { this.code = code; }
  public String getCode() { return code; }

  public static CommerceCatalogCategory fromCode(String value) {
    if (value == null || value.isBlank()) return ALL;
    return Arrays.stream(values()).filter(v -> v.code.equalsIgnoreCase(value.trim()) || v.name().equalsIgnoreCase(value.trim()))
        .findFirst().orElseThrow(() -> new IllegalArgumentException("Unsupported commerce catalog category: " + value));
  }
}
