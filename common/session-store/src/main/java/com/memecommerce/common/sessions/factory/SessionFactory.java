package com.memecommerce.common.sessions.factory;

import com.memecommerce.common.aws.AwsClients;
import com.memecommerce.common.sessions.constant.SessionConstants;
import com.memecommerce.common.sessions.repository.SessionRepositoryImplV1;
import com.memecommerce.common.sessions.service.SessionServiceImplV1;
import com.memecommerce.common.sessions.service.SessionServiceV1;
import java.time.Duration;

public final class SessionFactory {

  private SessionFactory() {}

  public static SessionServiceV1 fromEnv() {
    final String table = mustGetEnv(
        "SESSIONS_TABLE_NAME", SessionConstants.MY_SESSION_TABLE);
    final long ttlSec = Long.parseLong(
        System.getenv().getOrDefault(
            "SESSION_TTL_SEC", "2592000")
    );

    var repo = new SessionRepositoryImplV1(
        AwsClients.ENH, table, Duration.ofSeconds(ttlSec));
    return new SessionServiceImplV1(repo);
  }

  private static String mustGetEnv(String key, String defaultValue) {
    var v = System.getenv(key);
    if (v == null || v.isBlank()) {
      return defaultValue;
    }
    return v;
  }
}