package com.memecommerce.user.auth.infra.env;

public class SystemEnvProvider implements EnvProvider {
  @Override
  public String get(String key) {
    return System.getenv(key);
  }
}
