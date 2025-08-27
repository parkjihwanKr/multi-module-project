package com.memecommerce.postConfirm.record;

import java.util.Objects;

public final class ProviderIdentity {
  private final String providerName;
  private final String providerUserId;
  private final Long dateCreatedSec;

  public ProviderIdentity(String providerName, String providerUserId, Long dateCreatedSec) {
    this.providerName = providerName;
    this.providerUserId = providerUserId;
    this.dateCreatedSec = dateCreatedSec;
  }

  // record와 동일한 이름의 접근자
  public String providerName()   { return providerName; }
  public String providerUserId() { return providerUserId; }
  public Long   dateCreatedSec() { return dateCreatedSec; }

  @Override public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof ProviderIdentity that)) return false;
    return Objects.equals(providerName, that.providerName)
        && Objects.equals(providerUserId, that.providerUserId)
        && Objects.equals(dateCreatedSec, that.dateCreatedSec);
  }
  @Override public int hashCode() {
    return Objects.hash(providerName, providerUserId, dateCreatedSec);
  }
  @Override public String toString() {
    return "ProviderIdentity[" +
        "providerName=" + providerName +
        ", providerUserId=" + providerUserId +
        ", dateCreatedSec=" + dateCreatedSec + ']';
  }
}

