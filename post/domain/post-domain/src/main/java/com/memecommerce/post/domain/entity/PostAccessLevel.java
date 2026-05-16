package com.memecommerce.post.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.memecommerce.post.domain.exception.PostCustomException;
import com.memecommerce.post.domain.exception.PostExceptionCode;
import java.util.List;
import java.util.Locale;

public enum PostAccessLevel {
  PUBLIC("PUBLIC"),
  USER("USER"),
  SELLER("SELLER"),
  ADMIN("ADMIN");

  private final String code;

  PostAccessLevel(String code) {
    this.code = code;
  }

  @JsonValue
  public String getCode() {
    return code;
  }

  @JsonCreator
  public static PostAccessLevel from(String value) {
    if (value == null || value.isBlank()) {
      return PUBLIC;
    }

    String normalized = value.trim().toUpperCase(Locale.ROOT);
    for (PostAccessLevel accessLevel : values()) {
      if (accessLevel.code.equals(normalized)) {
        return accessLevel;
      }
    }
    return PUBLIC;
  }

  public static List<PostAccessLevel> visibleTo(String role) {
    String normalized = normalizeRole(role);
    if (normalized == null) {
      return List.of(PUBLIC);
    }

    return switch (normalized) {
      case "ADMIN" -> List.of(PUBLIC, USER, SELLER, ADMIN);
      case "SELLER", "ILLUSTRATOR" -> List.of(PUBLIC, USER, SELLER);
      case "USER" -> List.of(PUBLIC, USER);
      default -> List.of(PUBLIC);
    };
  }

  public static boolean canAccess(PostAccessLevel accessLevel, String role) {
    PostAccessLevel target = accessLevel == null ? PUBLIC : accessLevel;
    return visibleTo(role).contains(target);
  }

  private static String normalizeRole(String role) {
    if (role == null || role.isBlank()) {
      return null;
    }

    String normalized = role.trim().toUpperCase(Locale.ROOT);
    return normalized.startsWith("ROLE_")
        ? normalized.substring("ROLE_".length())
        : normalized;
  }

  public static PostAccessLevel canCrud(
      PostAccessLevel accessLevel, String role){
    String normalized = normalizeRole(role);
    if (normalized == null) {
      throw new PostCustomException(PostExceptionCode.UNAUTHORIZED_CREATE_OR_UPDATE);
    }

    List<PostAccessLevel> allowedAccessLevels = switch (normalized) {
      case "USER" -> List.of(PUBLIC, USER);
      case "SELLER", "ILLUSTRATOR" -> List.of(PUBLIC, USER, SELLER);
      case "ADMIN" -> List.of(PUBLIC, USER, SELLER, ADMIN);
      default -> throw new PostCustomException(PostExceptionCode.UNAUTHORIZED_CREATE_OR_UPDATE);
    };

    if (!allowedAccessLevels.contains(accessLevel)) {
      throw new PostCustomException(PostExceptionCode.UNAUTHORIZED_CREATE_OR_UPDATE);
    }

    return accessLevel;
  }
}
