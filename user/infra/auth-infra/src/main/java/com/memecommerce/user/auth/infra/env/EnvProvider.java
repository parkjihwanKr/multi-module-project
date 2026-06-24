package com.memecommerce.user.auth.infra.env;

public interface EnvProvider {
  String get(String key);
}
