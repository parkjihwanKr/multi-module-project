package com.memecommerce.domain.user.entity;

import com.memecommerce.global.common.CommonEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@Builder
@AllArgsConstructor
@Table(name = "users")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends CommonEntity {

  // fields
  @Id
  @GeneratedValue
  @Column(columnDefinition = "UUID", updatable = false, nullable = false)
  private UUID id;

  @Column(nullable = false, unique = true, length = 100)
  private String email;

  @Column(length = 20, unique = true)
  private String nickname;

  @Column(name = "profile_image")
  private String profileImage;

/*  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private UserRole role;*/

  @Column(nullable = false)
  private Integer age;

/*  @Enumerated(EnumType.STRING)
  @Column(nullable = false, updatable = false)
  private Gender gender;*/

  @Column(nullable = false)
  private String name;

  @Column(nullable = false)
  private String contact;

  @Column(nullable = false)
  private LocalDate birthDate;

  private String address;

  @Builder.Default
  private String companyName = null;

/*
  @Builder.Default
  @Column(nullable = false)
  @Enumerated(EnumType.STRING)
  private SellerStatus sellerStatus = SellerStatus.NONE;

  // relation
  @Builder.Default
  @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<UserOAuthProvider> oauthProviderList = new ArrayList<>();
*/

  // entity method
  public void updateProfile(
      String profileImage,  String nickname, String contact, String address) {
    if (contact != null && !contact.equals(this.contact)) {
      this.contact = contact;
    }
    if (nickname != null && !nickname.equals(this.nickname)) {
      this.nickname = nickname;
    }
    if (address != null && !address.equals(this.address)) {
      this.address = address;
    }
    if (profileImage != null && !profileImage.equals(this.profileImage)) {
      this.profileImage = profileImage;
    }
  }
}
