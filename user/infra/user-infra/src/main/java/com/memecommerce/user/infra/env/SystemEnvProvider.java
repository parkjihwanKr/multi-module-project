package com.memecommerce.user.infra.env;

public class SystemEnvProvider implements EnvProvider {
  @Override
  public String get(String key) {
    return System.getenv(key);
  }
}
