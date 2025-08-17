package com.memecommerce.api.user.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserRequestDto {
  private String providerUserId;
  private String name;
  private String customEmail;
  private String provider;
  private Integer customAge;
  private String customAgeGroup;
  private String customContact;
}
