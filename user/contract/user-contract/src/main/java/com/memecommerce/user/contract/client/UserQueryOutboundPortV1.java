package com.memecommerce.user.contract.client;

import com.memecommerce.user.contract.snapshot.MyPageUserIdentitySnapshot;
import com.memecommerce.user.contract.snapshot.UserFileIdentitySnapshot;
import com.memecommerce.user.contract.snapshot.UserIdentitySnapshot;
import com.memecommerce.user.contract.snapshot.UserSnapshot;

public interface UserQueryOutboundPortV1 {
  void validateUserOrThrow(String sub);
  UserSnapshot getUserSnapshot(String sub);
  void validateSellerOrAdminOrThrow(String sub);
  void validateSellerOrIllustratorOrAdminOrThrow(String sub);
  void validateSellerOrThrow(String sub);
  String isAllowedRoleAndGetNickname(String sub);
  String getPubId(String sub);
  UserFileIdentitySnapshot getUserFileIdentitySnapshot(String sub);
  UserIdentitySnapshot getIdentitySnapshot(String sub);
  void validAdminRole(String sub);
  String getNickname(String sub);
  UserIdentitySnapshot getAdmin();
  UserIdentitySnapshot getSeller(String sub);
  MyPageUserIdentitySnapshot getMyPageIdentitySnapshot(String sub);
}
