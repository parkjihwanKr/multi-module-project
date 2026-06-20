package com.memecomerce.session.infra.crypto;

public interface SessionRefreshTokenCipher {
  String encrypt(String refreshToken, String userSub, String sessionType);
  String decrypt(String storedRefreshToken, String userSub, String sessionType);
}
