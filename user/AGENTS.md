# User Module Rules

## Core Principle

User 모듈은 다음 원칙을 따른다.

```text
1. contract는 외부 공개 계약이며 domain을 의존하지 않는다.
2. domain은 가장 안쪽의 순수 정책 계층이며 다른 user 하위 모듈을 의존하지 않는다.
3. domain은 위에서 말한 순수 정책 계층임으로, aws sdk과 같은 의존성을 가지면 안된다.
4. app은 port/export/domain/contract를 조합해 유스케이스를 수행한다.
5. infra는 port/export의 구현체이며 app을 의존하지 않는다.
6. wiring은 composition root이며 app, infra, port, contract를 조립한다.
7. adapters는 Lambda 진입점이며 infra/domain entity를 직접 생성하거나 의존하지 않는다.
```

`UserSnapshot`은 타 BC에 공개되는 읽기 전용 사용자 요약 모델이므로 `:user:contract:user-contract`에 둔다.

`UserSnapshot`을 조회하는 인터페이스는 타 BC가 호출하는 공개 port이므로 `:user:port:user-export`에 둔다.

---

## Dependency Direction

```text
adapters → api, wiring
api      → contract
app      → contract, user-port, user-export, auth-export, auth-port, domain, external BC port
infra    → contract, user-port, user-export, auth-export, auth-port, domain, platform/common infrastructure
wiring   → app, infra, contract, user-port, user-export, auth-export, auth-port, external BC port
contract → common only
port     → contract, domain, common
export   → common only
domain   → common only
```

금지 방향은 다음과 같다.

```text
contract → domain       금지
contract → app          금지
contract → infra        금지
contract → port         금지

domain   → contract     금지
domain   → app          금지
domain   → infra        금지
domain   → port         금지

app      → infra        금지
infra    → app          금지

adapters → infra        금지
adapters → domain       금지
adapters → user-export  금지
adapters → auth-export  금지
adapters → auth-port    금지
```

타 도메인은 기본적으로 `user-contract`만 의존한다.

타 도메인이 User 정보를 조회해야 하는 경우에만 `user-export`를 의존할 수 있다.

타 도메인은 `user-infra`, `user-app`, `auth-export`, `auth-port`를 직접 의존하지 않는다.

인증 계약이 명시적으로 필요한 adapter 또는 orchestration만 `auth-contract`를 의존할 수 있다.

---

## Public Contract Rule

`contract`는 외부 공개 모델만 포함한다.

허용 예시:

```text
UserSnapshot
UserPublicProfile
GetMyInfoRequest
GetMyInfoResponse
PatchMyInfoRequest
PatchMyInfoResponse
AuthCallbackRequest
AuthCallbackResponse
AuthRefreshRequest
AuthRefreshResponse
```

금지 예시:

```text
User entity
UserRole domain enum
UserRepository
DynamoDB item
DynamoDB key schema
AWS SDK request/response
Application 내부 처리 Result
Infra command
```

`contract`의 DTO는 domain 타입을 필드로 노출하지 않는다.

비추천:

```java
public record UserSnapshot(
    String sub,
    String nickname,
    UserRole role
) {
}
```

추천:

```java
public record UserSnapshot(
    String sub,
    String nickname,
    String email,
    String role,
    long ver
) {
}
```

필요하다면 domain enum 대신 contract 전용 enum을 둔다.

```java
public enum UserRoleCode {
    ROLE_USER,
    ROLE_SELLER,
    ROLE_ADMIN
}
```

단, 현재 프로젝트의 Request DTO 규칙상 enum code를 문자열로 다루는 흐름이 많으므로 우선은 `String role`을 기본으로 한다.

---

## :user:adapters:lambda

일반 사용자 HTTP Lambda handler가 위치한다.

예시:

```text
GetMyInfoHandler
PatchMyInfoHandler
PatchUserRoleHandler
```

허용 의존:

```text
:user:api:user-api
:user:contract:user-contract
:user:wiring:user-wiring
common:api
```

금지 의존:

```text
:user:infra:user-infra
:user:domain:user-domain
:user:port:user-export
:user:port:auth-export
:user:port:auth-port
AWS SDK client 직접 생성
DynamoDB repository 직접 생성
```

handler는 다음 책임만 가진다.

```text
1. API Gateway request 수신
2. api parser/converter 호출
3. wiring에서 조립된 application contract 호출
4. response 변환
```

handler 내부에서 repository, DynamoDB client, domain entity를 직접 생성하지 않는다.

---

## :user:adapters:lambda-auth

Hosted UI callback, login, logout, refresh HTTP Lambda handler가 위치한다.

예시:

```text
AuthCallbackHandler
LoginHandler
LogoutHandler
RefreshHandler
```

허용 의존:

```text
:user:api:user-api
:user:contract:auth-contract
:user:wiring:auth-wiring
common:api
```

금지 의존:

```text
:user:infra:user-infra
:user:port:auth-export
:user:port:auth-port
:user:domain:user-domain
Cognito SDK client 직접 생성
DynamoDB repository 직접 생성
```

`auth-contract`는 client-facing 인증 계약만 포함한다.

`AuthCallbackExchangeResult`, `TokenBundle`, `CognitoTokenResponse` 같은 내부 처리 결과는 `auth-contract`에 두지 않는다.

---

## :user:adapters:lambda-cognito*

Cognito User Pool trigger handler가 위치한다.

배포 artifact는 다음처럼 분리한다.

```text
lambda-cognito
lambda-cognito-postauth
lambda-cognito-postconfirm
```

기본 규칙:

```text
1. trigger handler는 Cognito event를 수신한다.
2. 필요한 경우 auth-contract의 application contract를 호출한다.
3. Cognito SDK client, repository, domain entity를 직접 생성하지 않는다.
```

PostConfirmation처럼 저빈도 Lambda는 fatJar 최소화와 SnapStart 경량화를 우선한다.

---

## :user:api:user-api

외부 JSON Request DTO, Response DTO, Parser, Converter를 관리한다.

예시:

```text
GetMyInfoResponseDto
PatchMyInfoRequestDto
UserApiParser
UserApiConverter
AuthApiParser
AuthApiConverter
```

책임:

```text
1. API Gateway request body/query/path/header 파싱
2. 문자열 기반 외부 입력 검증
3. user-contract/auth-contract request로 변환
4. contract response를 HTTP response DTO로 변환
```

허용 의존:

```text
:user:contract:user-contract
:user:contract:auth-contract
common:api
common:contract
```

금지 의존:

```text
:user:app:user-app
:user:app:auth-app
:user:infra:user-infra
:user:domain:user-domain
AWS SDK
DynamoDB repository
```

API 계층은 infra 객체, repository 객체, AWS SDK 객체를 생성하지 않는다.

---

## :user:contract:user-contract

타 BC와 일반 사용자 adapter가 사용하는 공개 계약이다.

위치하는 것:

```text
UserSnapshot
UserPublicProfile
GetMyInfoApplicationServiceV1
PatchMyInfoApplicationServiceV1
GetMyInfoRequest
GetMyInfoResponse
PatchMyInfoRequest
PatchMyInfoResponse
PatchUserRoleRequest
PatchUserRoleResponse
```

위치하지 않는 것:

```text
User entity
UserRole domain enum
UserRepository
UserQueryRepositoryV1
UserQueryOutboundPortV1
UserPersistenceCommand
DynamoDB item
DynamoDB schema
```

규칙:

```text
1. contract는 domain을 의존하지 않는다.
2. contract는 repository/domain entity를 반환하지 않는다.
3. snapshot은 필요한 최소 필드만 노출한다.
4. 타 BC가 User 타입만 필요하면 user-contract만 의존한다.
5. 타 BC가 User 조회 기능까지 필요하면 user-export를 추가 의존한다.
```

`UserSnapshot` 예시:

```java
package com.memecommerce.user.contract;

public record UserSnapshot(
    String sub,
    String nickname,
    String email,
    String role,
    long ver
) {
}
```

---

## :user:contract:auth-contract

인증 adapter와 auth application 사이의 client-facing 계약이다.

위치하는 것:

```text
AuthApplicationServiceV1
AuthCallbackRequest
AuthCallbackResponse
AuthRefreshRequest
AuthRefreshResponse
AuthLogoutRequest
AuthLogoutResponse
PostConfirmRequest
PostConfirmResponse
```

위치하지 않는 것:

```text
AuthCallbackExchangeResult
AuthProcessStatus
TokenBundle
CognitoTokenClient
CognitoUserInfo
SessionPersistenceCommand
DynamoDB session item
```

규칙:

```text
1. auth-contract는 client-facing 계약만 둔다.
2. 내부 orchestration 결과는 auth-port에 둔다.
3. Cognito 요청/응답 객체는 auth-export에 둔다.
4. auth-contract는 user-domain을 의존하지 않는다.
```

---

## :user:port:user-port

User app이 persistence 또는 내부 user infra를 호출하기 위한 내부 SPI 계약이다.

위치하는 것:

```text
UserQueryRepositoryV1
UserCommandRepositoryV1
UserServiceV1
UserIdGenerator
UserPersistenceCommand
UserPatchCommand
UserRolePatchCommand
```

위치하지 않는 것:

```text
UserSnapshot
UserSnapshotExportPortV1
AuthApplicationServiceV1
DynamoDB client
DynamoDB item implementation
Repository implementation
```

허용 의존:

```text
:user:domain:user-domain
:user:contract:user-contract
common
```

규칙:

```text
1. user-port는 app이 infra를 모르기 위한 내부 SPI다.
2. user-port는 타 BC가 직접 의존하지 않는다.
3. 기존 consumer 이전용 deprecated 타입은 이 모듈에 추가하지 않는다.
4. 신규 타 BC 공개 타입은 user-contract 또는 user-export에 둔다.
```

---

## :user:port:user-export

타 BC가 User 정보를 조회하기 위한 공개 port이다.

위치하는 것:

```text
UserSnapshotExportPortV1
UserPublicProfileExportPortV1
```

예시:

```java
package com.memecommerce.user.port.export;

import com.memecommerce.user.contract.UserSnapshot;

public interface UserSnapshotExportPortV1 {

    UserSnapshot getBySub(String sub);
}
```

허용 의존:

```text
:user:contract:user-contract
common
```

금지 의존:

```text
:user:domain:user-domain
:user:infra:user-infra
:user:app:user-app
AWS SDK
```

규칙:

```text
1. user-export는 타 BC에 공개되는 조회 기능만 정의한다.
2. 반환 타입은 user-contract의 공개 DTO를 사용한다.
3. domain entity를 반환하지 않는다.
4. 구현체는 user-infra 또는 user-export-infra에 둔다.
```

타 BC 사용 예시:

```text
:order:app
  → :user:contract:user-contract
  → :user:port:user-export
```

타 BC 금지 예시:

```text
:order:app → :user:app:user-app
:order:app → :user:infra:user-infra
:order:app → :user:domain:user-domain
```

---

## :user:port:auth-export

Auth app이 Cognito 및 인증 인프라를 호출하기 위한 SPI 계약이다.

위치하는 것:

```text
AuthServiceV1
CognitoTokenClient
CognitoUserInfoClient
IdentityParser
TokenBundle
CognitoTokenRequest
CognitoTokenResponse
CognitoUserInfo
```

위치하지 않는 것:

```text
AuthApplicationServiceV1
AuthCallbackResponse
DynamoDB session item
Cognito SDK implementation
HTTP client implementation
```

허용 의존:

```text
:user:contract:auth-contract 필요 시
common
```

규칙:

```text
1. auth-export는 인증 인프라 호출용 SPI다.
2. 구현체나 AWS SDK client를 포함하지 않는다.
3. adapters 및 타 BC는 직접 의존하지 않는다.
```

---

## :user:port:auth-port

인증 application 내부 orchestration 계약을 관리한다.

위치하는 것:

```text
AuthProcessStatus
AuthCallbackExchangeResult
AuthSessionCommand
AuthSessionResult
AuthOrchestrationException
```

위치하지 않는 것:

```text
AuthApplicationServiceV1
CognitoTokenClient
DynamoDB repository implementation
UserSnapshot
```

허용 의존:

```text
:user:contract:auth-contract 필요 시
:user:contract:user-contract 필요 시
common
```

규칙:

```text
1. auth-port는 auth-app 내부 orchestration을 위한 계약이다.
2. adapters 및 타 BC는 직접 의존하지 않는다.
3. client-facing DTO는 auth-contract에 둔다.
4. Cognito 호출 SPI는 auth-export에 둔다.
```

---

## :user:app:user-app

일반 사용자 유스케이스를 수행한다.

예시:

```text
GetMyInfoApplicationServiceImplV1
PatchMyInfoApplicationServiceImplV1
PatchUserRoleApplicationServiceImplV1
```

허용 의존:

```text
:user:contract:user-contract
:user:port:user-port
:user:port:user-export 필요 시
:user:domain:user-domain
external BC port
common
```

금지 의존:

```text
:user:infra:user-infra
:user:wiring:user-wiring
:user:adapters:lambda
AWS SDK
DynamoDB client
API Gateway event
```

규칙:

```text
1. app은 유스케이스와 트랜잭션 흐름을 담당한다.
2. app은 repository 구현체를 직접 알지 않는다.
3. app은 port interface만 호출한다.
4. app은 HTTP request/response DTO를 직접 다루지 않는다.
5. app은 infra 구현체를 생성하지 않는다.
```

---

## :user:app:auth-app

인증 유스케이스를 수행한다.

예시:

```text
AuthApplicationServiceImplV1
AuthCallbackApplicationServiceImplV1
RefreshAuthApplicationServiceImplV1
LogoutAuthApplicationServiceImplV1
PostConfirmApplicationServiceImplV1
```

허용 의존:

```text
:user:contract:auth-contract
:user:contract:user-contract
:user:port:auth-export
:user:port:auth-port
:user:port:user-port
:user:domain:user-domain
session port
common
```

금지 의존:

```text
:user:infra:user-infra
:user:wiring:auth-wiring
:user:adapters:lambda-auth
Cognito SDK client
DynamoDB client
HTTP client implementation
```

규칙:

```text
1. auth-app은 인증 흐름 orchestration을 담당한다.
2. Cognito HTTP 호출 세부사항을 직접 알지 않는다.
3. DynamoDB session 저장 구현을 직접 알지 않는다.
4. auth-export/auth-port/user-port만 통해 외부 기능을 호출한다.
```

---

## :user:infra:user-infra

DynamoDB repository, Cognito client, Auth/User service 등 실제 인프라 구현체가 위치한다.

위치하는 것:

```text
UserQueryRepositoryImplV1
UserCommandRepositoryImplV1
UserSnapshotExportPortImplV1
CognitoTokenClientImplV1
CognitoUserInfoClientImplV1
AuthServiceImplV1
UserDdbMapper
UserDdbSchema
UserDdbExpressions
UserDdbTokens
```

구현하는 것:

```text
:user:port:user-port
:user:port:user-export
:user:port:auth-export
:user:port:auth-port 필요 시
```

허용 의존:

```text
:user:contract:user-contract
:user:contract:auth-contract 필요 시
:user:port:user-port
:user:port:user-export
:user:port:auth-export
:user:port:auth-port
:user:domain:user-domain
AWS SDK
platform/common infrastructure
```

금지 의존:

```text
:user:app:user-app
:user:app:auth-app
:user:wiring:user-wiring
:user:adapters:lambda
```

규칙:

```text
1. infra는 port/export의 구현체다.
2. infra는 app을 의존하지 않는다.
3. infra는 User entity를 DynamoDB item으로 변환할 수 있다.
4. infra는 User entity를 UserSnapshot으로 변환할 수 있다.
5. DynamoDB client 생성은 infra factory 또는 wiring에서 담당한다.
```

`UserSnapshotExportPortImplV1` 예시:

```java
package com.memecommerce.user.infra.export;

import com.memecommerce.user.contract.UserSnapshot;
import com.memecommerce.user.domain.User;
import com.memecommerce.user.port.export.UserSnapshotExportPortV1;
import com.memecommerce.user.port.user.UserQueryRepositoryV1;

public final class UserSnapshotExportPortImplV1 implements UserSnapshotExportPortV1 {

    private final UserQueryRepositoryV1 userQueryRepository;

    public UserSnapshotExportPortImplV1(UserQueryRepositoryV1 userQueryRepository) {
        this.userQueryRepository = userQueryRepository;
    }

    @Override
    public UserSnapshot getBySub(String sub) {
        User user = userQueryRepository.findBySub(sub);

        return new UserSnapshot(
            user.getSub(),
            user.getId(),
            user.getEmail(),
            user.getRole().getCode(),
            user.getVer()
        );
    }
}
```

---

## :user:infra:user-export-infra

선택 모듈이다.

`user-infra`가 너무 커지거나, 타 BC 공개 조회 구현체를 별도 artifact로 분리하고 싶을 때만 사용한다.

위치하는 것:

```text
UserSnapshotExportPortImplV1
UserPublicProfileExportPortImplV1
```

허용 의존:

```text
:user:contract:user-contract
:user:port:user-export
:user:port:user-port
:user:domain:user-domain
```

규칙:

```text
1. user-export-infra는 user-export의 구현체만 둔다.
2. DynamoDB client 생성은 직접 하지 않는다.
3. UserQueryRepositoryV1 또는 필요한 repository interface를 주입받는다.
4. repository 구현 자체는 user-infra가 담당한다.
```

단순한 구조를 원하면 `user-export-infra`를 두지 않고 `user-infra` 내부에 구현체를 둔다.

---

## :user:domain:user-domain

User 핵심 도메인 모델과 정책을 관리한다.

위치하는 것:

```text
User
UserRole
Gender
UserStatus
UserValidator
UserExceptionCode
```

허용 의존:

```text
common:domain
```

금지 의존:

```text
:user:contract:user-contract
:user:contract:auth-contract
:user:port:user-port
:user:port:user-export
:user:app:user-app
:user:infra:user-infra
AWS SDK
DynamoDB annotation 신규 추가
API DTO
```

규칙:

```text
1. domain은 가장 안쪽 계층이다.
2. domain은 다른 user 하위 모듈을 의존하지 않는다.
3. domain은 타 BC를 의존하지 않는다.
4. domain은 HTTP, JSON, DDB, Cognito를 모른다.
5. 기존 DynamoDB annotation/converter는 호환 대상으로 보되, 신규 AWS 전용 매핑 책임은 infra에 둔다.
```

---

## :user:wiring:user-wiring

일반 사용자 Lambda용 composition root다.

위치하는 것:

```text
GetMyInfoWiring
PatchMyInfoWiring
PatchUserRoleWiring
```

허용 의존:

```text
:user:contract:user-contract
:user:api:user-api
:user:app:user-app
:user:infra:user-infra
:user:port:user-port
:user:port:user-export
external BC port
platform/common infrastructure
```

규칙:

```text
1. wiring은 app, infra, port, contract를 조립한다.
2. wiring은 repository, service, client에 실제 의존성을 주입한다.
3. null placeholder를 사용하지 않는다.
4. adapters나 API DTO에 비즈니스 의존성을 역으로 주입하지 않는다.
5. Lambda별 최소 wiring을 우선한다.
```

`GetMyInfoHandler`는 전체 `PlatformWiring`을 사용하지 않고 전용 wiring을 둔다.

추천:

```text
GetMyInfoHandler
  → GetMyInfoWiring
      → GetMyInfoApplicationServiceImplV1
      → UserQueryRepositoryImplV1
      → DynamoDbClient
```

비추천:

```text
GetMyInfoHandler
  → PlatformWiring
      → 모든 도메인 app/infra/repository
```

---

## :user:wiring:auth-wiring

인증 Lambda용 composition root다.

위치하는 것:

```text
AuthCallbackWiring
RefreshAuthWiring
LogoutAuthWiring
PostConfirmWiring
```

허용 의존:

```text
:user:contract:auth-contract
:user:contract:user-contract
:user:api:user-api
:user:app:auth-app
:user:infra:user-infra
:user:port:auth-export
:user:port:auth-port
:user:port:user-port
session port
platform/common infrastructure
```

규칙:

```text
1. auth-wiring은 인증 흐름에 필요한 app/infra/port를 조립한다.
2. Cognito client, session repository, user repository를 실제 구현체로 연결한다.
3. 인증 HTTP Lambda와 Cognito trigger Lambda는 필요한 wiring만 사용한다.
4. 모든 인증 handler가 하나의 거대한 PlatformWiring을 공유하지 않는다.
```

---

## Cross-BC Dependency Rule

타 BC가 User 정보를 표시만 해야 하는 경우:

```text
:other:app
  → :user:contract:user-contract
```

타 BC가 User 정보를 조회해야 하는 경우:

```text
:other:app
  → :user:contract:user-contract
  → :user:port:user-export
```

타 BC가 의존하면 안 되는 것:

```text
:other:app → :user:domain:user-domain
:other:app → :user:app:user-app
:other:app → :user:infra:user-infra
:other:app → :user:port:user-port
:other:app → :user:port:auth-export
:other:app → :user:port:auth-port
```

예시:

```text
:order:app
  → :user:contract:user-contract
  → :user:port:user-export
```

```text
:my-page:app
  → :user:contract:user-contract
  → :user:port:user-export
  → :order:port:order-export
  → :cart:port:cart-export
```

---

## UserSnapshot Placement

`UserSnapshot` 위치:

```text
:user:contract:user-contract
```

`UserSnapshot` 조회 인터페이스 위치:

```text
:user:port:user-export
```

`UserSnapshot` 조회 구현체 위치:

```text
:user:infra:user-infra
```

또는 선택적으로:

```text
:user:infra:user-export-infra
```

최종 구조:

```text
:user:contract:user-contract
  └─ UserSnapshot

:user:port:user-export
  └─ UserSnapshotExportPortV1

:user:infra:user-infra
  └─ UserSnapshotExportPortImplV1
```

---

## GetMyInfo Lambda Minimal Dependency Rule

`GET /v1/users/me` Lambda는 최소 의존성을 유지한다.

허용 흐름:

```text
get-my-info-lambda
  → user-api
  → user-contract
  → user-wiring
      → user-app
      → user-port
      → user-infra
      → user-domain
```

금지 흐름:

```text
get-my-info-lambda
  → platform-wiring
  → product-app
  → order-app
  → promotion-app
  → commerce-catalog-app
```

`GetMyInfoHandler`는 다음 도메인 모듈을 끌고 오면 안 된다.

```text
product
order
promotion
emoji
meme-emoji
commerce-catalog
payment
cart
```

검증 명령:

```powershell
./gradlew :user:adapters:get-my-info-lambda:dependencies --configuration runtimeClasspath
```

```powershell
./gradlew :user:adapters:get-my-info-lambda:shadowJar
```

```powershell
jar tf user\adapters\get-my-info-lambda\build\libs\get-my-info-lambda-all.jar > get-my-info-jar-list.txt
```

```powershell
findstr /i "product order promotion emoji meme commerce payment cart" get-my-info-jar-list.txt
```

---

## Gradle Dependency Examples

### user-contract

```gradle
dependencies {
    api(project(":common:contract"))
}
```

금지:

```gradle
dependencies {
    implementation(project(":user:domain:user-domain"))
}
```

### user-domain

```gradle
dependencies {
    api(project(":common:domain"))
}
```

### user-export

```gradle
dependencies {
    api(project(":user:contract:user-contract"))
    api(project(":common:contract"))
}
```

금지:

```gradle
dependencies {
    implementation(project(":user:domain:user-domain"))
    implementation(project(":user:infra:user-infra"))
}
```

### user-port

```gradle
dependencies {
    api(project(":user:domain:user-domain"))
    api(project(":user:contract:user-contract"))
    api(project(":common:domain"))
}
```

### user-app

```gradle
dependencies {
    implementation(project(":user:contract:user-contract"))
    implementation(project(":user:port:user-port"))
    implementation(project(":user:port:user-export"))
    implementation(project(":user:domain:user-domain"))
}
```

금지:

```gradle
dependencies {
    implementation(project(":user:infra:user-infra"))
}
```

### user-infra

```gradle
dependencies {
    implementation(project(":user:contract:user-contract"))
    implementation(project(":user:port:user-port"))
    implementation(project(":user:port:user-export"))
    implementation(project(":user:domain:user-domain"))

    implementation(platform("software.amazon.awssdk:bom:<version>"))
    implementation("software.amazon.awssdk:dynamodb")
    implementation("software.amazon.awssdk:cognitoidentityprovider")
}
```

금지:

```gradle
dependencies {
    implementation(project(":user:app:user-app"))
}
```

### user-wiring

```gradle
dependencies {
    implementation(project(":user:contract:user-contract"))
    implementation(project(":user:api:user-api"))
    implementation(project(":user:app:user-app"))
    implementation(project(":user:infra:user-infra"))
    implementation(project(":user:port:user-port"))
    implementation(project(":user:port:user-export"))
}
```

### get-my-info-lambda

```gradle
dependencies {
    implementation(project(":user:api:user-api"))
    implementation(project(":user:contract:user-contract"))
    implementation(project(":user:wiring:user-wiring"))

    implementation("com.amazonaws:aws-lambda-java-core:<version>")
    implementation("com.amazonaws:aws-lambda-java-events:<version>")
}
```

---

## Deployment Mapping

일반 사용자 Lambda artifact:

```text
:user:adapters:lambda-user-adapters
```

인증 HTTP Lambda artifact:

```text
:user:adapters:lambda-user-auth
```

Cognito 기본 trigger artifact:

```text
:user:adapters:lambda-user-cognito
```

PostAuthentication artifact:

```text
:user:adapters:lambda-user-cognito-postauth
```

PostConfirmation artifact:

```text
:user:adapters:lambda-user-cognito-postconfirm
```

User HTTP stack:

```text
infra/cfn/user/user.yml
```

Cognito/Auth stack:

```text
infra/cfn/user/auth.yml
```

---

## Naming Rule

`contract`는 외부 공개 DTO와 inbound application contract를 의미한다.

```text
:user:contract:user-contract
:user:contract:auth-contract
```

`user-port`는 user app이 내부 infra를 호출하기 위한 SPI다.

```text
:user:port:user-port
```

`user-export`는 타 BC가 User 정보를 조회하기 위한 공개 port다.

```text
:user:port:user-export
```

`auth-export`는 auth app이 Cognito/auth infra를 호출하기 위한 SPI다.

```text
:user:port:auth-export
```

`auth-port`는 auth app 내부 orchestration 계약이다.

```text
:user:port:auth-port
```

이름이 혼동될 경우 다음 기준을 적용한다.

```text
타 BC가 호출한다      → user-export
app이 infra를 호출한다 → user-port 또는 auth-export
client-facing DTO다    → contract
domain 정책이다        → domain
구현체다               → infra
조립이다               → wiring
Lambda 진입점이다      → adapters
```

---

## Review Checklist

PR 또는 Codex 수정 후 다음을 확인한다.

```text
1. contract가 domain을 의존하지 않는가?
2. domain이 contract/port/app/infra를 의존하지 않는가?
3. app이 infra를 의존하지 않는가?
4. infra가 app을 의존하지 않는가?
5. adapters가 infra/domain을 직접 의존하지 않는가?
6. 타 BC가 user-domain/user-infra/user-app을 의존하지 않는가?
7. UserSnapshot이 user-contract에 있는가?
8. UserSnapshotExportPortV1이 user-export에 있는가?
9. UserSnapshotExportPortImplV1이 infra 계층에 있는가?
10. GetMyInfo Lambda runtimeClasspath에 product/order/promotion/commerce/payment/cart가 없는가?
```
