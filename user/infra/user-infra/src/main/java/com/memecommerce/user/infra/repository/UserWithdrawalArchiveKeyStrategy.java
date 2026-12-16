package com.memecommerce.user.infra.repository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

final class UserWithdrawalArchiveKeyStrategy {
  private static final String ARCHIVE_PREFIX = "withdrawals/v1/";

  private UserWithdrawalArchiveKeyStrategy() {}

  static String getArchiveKey(String userSub, long withdrawnAt) {
    return ARCHIVE_PREFIX + hashUserSub(userSub) + "/" + withdrawnAt + ".json";
  }

  private static String hashUserSub(String userSub) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
          .digest(userSub.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("SHA-256 is unavailable", e);
    }
  }
}
