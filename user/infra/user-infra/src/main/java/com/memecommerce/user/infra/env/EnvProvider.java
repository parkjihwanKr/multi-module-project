package com.memecommerce.user.infra.env;

public interface EnvProvider {
  String get(String key);
}