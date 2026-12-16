package com.memecommerce.user.port.export.service;

import com.memecommerce.user.port.export.snapshot.MyPageUserIdentitySnapshot;
import com.memecommerce.user.port.export.snapshot.UserFileIdentitySnapshot;
import com.memecommerce.user.port.export.snapshot.UserIdentitySnapshot;
import com.memecommerce.user.port.export.snapshot.UserSnapshot;

public interface UserQueryOutboundPortV1 {
  void validateUserOrThrow(String sub);
  String getEmail(String sub);
  UserSnapshot getUserSnapshot(String sub);
  void validateSellerOrAdminOrThrow(String sub);
  void validateSellerOrIllustratorOrAdminOrThrow(String sub);
  void validateSellerOrThrow(String sub);
  String isAllowedRoleAndGetNickname(String sub);
  String getPubId(String sub);
  UserFileIdentitySnapshot getUserFileIdentitySnapshot(String sub);
  UserFileIdentitySnapshot validateRoleApplicationOrThrow(String sub, String requestedRole);
  UserIdentitySnapshot getIdentitySnapshot(String sub);
  void validAdminRole(String sub);
  String getNickname(String sub);
  UserIdentitySnapshot getAdmin();
  UserIdentitySnapshot getSeller(String sub);
  MyPageUserIdentitySnapshot getMyPageIdentitySnapshot(String sub);
}
