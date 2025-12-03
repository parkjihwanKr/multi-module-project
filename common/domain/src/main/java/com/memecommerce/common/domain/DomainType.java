package com.memecommerce.common.domain;

import com.memecommerce.common.exception.GlobalCustomException;
import com.memecommerce.common.exception.GlobalExceptionCode;
import java.util.Set;

public enum DomainType {
  USER, ORDER, PRODUCT, SESSION, PAYMENT, FILE, ;

  public static DomainType getCode(DomainType domainType) {
    Set<DomainType> domainTypeSet = Set.of(USER, ORDER, PRODUCT, SESSION, PAYMENT, FILE);
    String myDomainType = null;
    for (DomainType myDomain : domainTypeSet) {
      if(domainTypeSet.contains(myDomain))
        myDomainType = domainType.name();
    }
    if(myDomainType == null)
      throw new GlobalCustomException(GlobalExceptionCode.NOT_EXIST_DOMAIN_TYPE);
    return domainType;
  }
}
