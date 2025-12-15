package com.memecommerce.common.domain;

public enum DomainType {
  USER, ORDER, PRODUCT, SESSION, PAYMENT, FILE, ;
  private String code;
  public String getCode(){
    return code;
  }
  public static DomainType fromString(String code) {
    try {
      return DomainType.valueOf(code.toUpperCase());
    } catch (IllegalArgumentException e) {
      throw new RuntimeException("잘못된 도메인 타입 "+code+ " 에러입니다.");
    }
  }
}
