package com.memecommerce.reaction.port.usecase.sort;

import java.util.Locale;

public enum ReactionPageSort {
  LATEST("LATEST"),
  OLDEST("OLDEST"),
  MOST_USED("MOST_USED"),
  LEAST_USED("LEAST_USED");

  private final String code;

  ReactionPageSort(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static ReactionPageSort from(String value) {
    if (value == null || value.isBlank()) {
      return MOST_USED;
    }

    String normalized = value
        .trim()
        .replace("-", "_")
        .toUpperCase(Locale.ROOT);

    for (ReactionPageSort sort : values()) {
      if (sort.code.equals(normalized)) {
        return sort;
      }
    }

    throw new IllegalArgumentException("Unsupported reaction page sort: " + value);
  }

  public static ReactionPageSort getDefault(){
    return LATEST;
  }

  public boolean isCreatedAtSort() {
    return this == LATEST || this == OLDEST;
  }

  public boolean isCountSort() {
    return this == MOST_USED || this == LEAST_USED;
  }

  public boolean isAscending() {
    return this == OLDEST || this == LEAST_USED;
  }

  public boolean isDescending() {
    return this == LATEST || this == MOST_USED;
  }
}