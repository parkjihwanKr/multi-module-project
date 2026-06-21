package com.memecommerce.user.contract.snapshot;

import com.memecommerce.user.domain.entity.Role;
import java.util.Locale;

public class UserSnapshotSupport {
  private UserSnapshotSupport(){}

  public static String getNormalizedRole(Role role){
    return removePrefix(role.getAuthority());
  }

  public static String getNormalizedAuthority(String authority){
    return removePrefix(authority);
  }

  private static String removePrefix(String authority){
    String prefix = "ROLE_";
    String normalizedAuthority = authority.toUpperCase(Locale.ROOT);
    if (!normalizedAuthority.startsWith(prefix)) return normalizedAuthority;
    return normalizedAuthority.substring(prefix.length());
  }
}
