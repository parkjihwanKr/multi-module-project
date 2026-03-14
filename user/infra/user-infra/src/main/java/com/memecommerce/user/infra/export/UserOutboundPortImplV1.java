package com.memecommerce.user.infra.export;

import com.memecommerce.user.domain.entity.Role;
import com.memecommerce.user.domain.entity.User;
import com.memecommerce.user.domain.exception.UserCustomException;
import com.memecommerce.user.domain.exception.UserExceptionCode;
import com.memecommerce.user.port.export.UserOutboundPortV1;
import com.memecommerce.user.port.repository.UserAtomicRepositoryV1;
import com.memecommerce.user.port.repository.UserCrudRepositoryV1;
import com.memecommerce.user.port.repository.UserRepositoryV1;
import com.memecommerce.user.port.snapshot.UserSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class UserOutboundPortImplV1 implements UserOutboundPortV1 {
  private final UserCrudRepositoryV1 userCrudRepository;

  @Override
  public void validateUserOrThrow(String sub) {
    userCrudRepository.findBySub(sub).orElseThrow(
        () -> new UserCustomException(UserExceptionCode.NOT_FOUND));
  }

  @Override
  public UserSnapshot getUserSnapshot(String sub) {
    User user = userCrudRepository.findBySub(sub).orElseThrow(
        ()-> new UserCustomException(UserExceptionCode.NOT_FOUND));
    return UserSnapshot.from(user);
  }

  @Override
  public String isAllowedRoleAndGetNickname(String sub) {
    User allowedUser = userCrudRepository.getUser(sub);
    if(allowedUser.getRole().getAuthority().equals("ROLE_USER"))
      throw new IllegalStateException("해당 유저는 권한이 없습니다.");
    return allowedUser.getNickname();
  }

  @Override
  public void validateSellerOrAdminOrThrow(String sub){
    User admin = userCrudRepository.findBySub(sub).orElseThrow(
        () -> new UserCustomException(UserExceptionCode.NOT_FOUND));
    if(admin.getRole().equals(Role.USER))
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
  }

  @Override
  public void validateSellerOrThrow(String sub){
    User admin = userCrudRepository.findBySub(sub).orElseThrow(
        () -> new UserCustomException(UserExceptionCode.NOT_FOUND));
    if(!admin.getRole().equals(Role.SELLER))
      throw new UserCustomException(UserExceptionCode.UNAUTHORIZED_USER);
  }


  @Override
  public String getPubId(String sub) {
    return userCrudRepository.getPubIdBySubOrThrow(sub);
  }
}
