# User Module Rules

## Dependency Direction

```text
adapters → api, contract
api      → contract
app      → contract, export, auth-port, domain, external BC port
infra    → export, auth-port, domain, platform/common infrastructure
wiring   → app, infra, export-infra, contract, export, external BC port
contract → common, user-domain only when an existing projection factory requires it
export   → contract, auth-port, domain, common
domain   → common
```

타 도메인은 `user-contract`만 의존한다. 인증 계약이 명시적으로 필요한 adapter 또는 orchestration만 `auth-contract`를 의존할 수 있다. 타 도메인은 `user-export`, `auth-export`, `auth-port`, `user-infra`를 직접 의존하지 않는다.

## :user:adapters:lambda

- 일반 사용자 HTTP Lambda handler가 위치한다.
- `:user:api:user-api`와 `:user:contract:user-contract`를 통해 요청을 변환하고 application contract를 호출한다.
- `user-export`, `user-infra`, domain entity를 직접 의존하거나 생성하지 않는다.

## :user:adapters:lambda-auth

- Hosted UI callback, login, logout, refresh HTTP Lambda handler가 위치한다.
- `:user:contract:auth-contract`만 client-facing 인증 계약으로 사용한다.
- `auth-export`, `auth-port`, `user-infra`를 직접 의존하지 않는다.

## :user:adapters:lambda-cognito*

- Cognito User Pool trigger handler가 위치한다.
- 기본 trigger는 `lambda-cognito`, PostAuthentication은 `lambda-cognito-postauth`, PostConfirmation은 `lambda-cognito-postconfirm`에서 각각 별도 artifact로 배포한다.
- trigger에서 application 호출이 필요하면 `auth-contract`를 사용한다.

## :user:api:user-api

- 외부 JSON Request DTO와 `UserApiConverter`를 관리한다.
- 문자열 기반 외부 입력을 `user-contract`의 application request로 변환한다.
- infra 객체, repository 객체 또는 AWS SDK 객체를 생성하지 않는다.

## :user:contract:user-contract

- 타 BC가 User 정보를 조회할 때 사용하는 유일한 공개 계약이다.
- `UserQueryOutboundPortV1`, User Snapshot, 일반 사용자 application request/response가 위치한다.
- Snapshot은 필요한 최소 필드만 노출하고 repository/domain entity 자체를 반환하지 않는다.

## :user:contract:auth-contract

- 인증 adapter와 auth application 사이의 client-facing 계약이다.
- `AuthApplicationServiceV1`, callback/post-confirm request 및 인증 response가 위치한다.
- `AuthCallbackExchangeResult` 같은 내부 처리 결과는 이 모듈에 두지 않는다.

## :user:port:user-export

- User app/infra 내부에서 사용하는 SPI 계약이다.
- Repository, `UserServiceV1`, generator, persistence command가 위치한다.
- 타 BC와 adapters는 이 모듈을 직접 의존하지 않는다.

## :user:port:auth-export

- User 인증 흐름이 Cognito 및 인증 인프라를 호출하기 위한 SPI 계약이다.
- `AuthServiceV1`, `CognitoTokenClient`, `IdentityParser`, `TokenBundle`, Cognito 요청 객체가 위치한다.
- 구현체나 AWS SDK client를 포함하지 않는다.

## :user:port:auth-port

- 인증 application 내부 orchestration 계약을 관리한다.
- `AuthProcessStatus`, 인증 처리 Result, 인증 orchestration exception이 위치한다.
- adapters 및 타 BC는 이 모듈을 직접 의존하지 않는다.

## :user:port:user-port

- 기존 consumer 이전을 위한 deprecated 호환 모듈이다.
- 신규 타입을 추가하지 않는다.
- 타 BC의 `user-contract` 전환이 끝나면 settings와 workflow에서 제거한다.

## :user:app:user-app

- `user-contract`, `user-export`, `user-domain`을 조합해 일반 사용자 유스케이스를 수행한다.
- 다른 BC가 필요하면 해당 BC의 port만 의존하며 app/infra 구현을 직접 의존하지 않는다.

## :user:app:auth-app

- `auth-contract`, `auth-export`, `auth-port`, `user-export`, `user-domain`과 session port를 조합해 인증 유스케이스를 수행한다.
- Cognito HTTP 호출과 DynamoDB 구현 세부사항을 직접 알지 않는다.

## :user:infra:user-infra

- DynamoDB repository, Cognito client, Auth/User service 등 실제 인프라 구현체가 위치한다.
- `user-export`, `auth-export`, `auth-port`를 구현한다.
- 타 BC와 adapters는 이 모듈을 직접 의존하지 않는다.

## :user:infra:user-export-infra

- `user-contract`의 타 BC 공개 조회 인터페이스 구현체가 위치한다.
- `UserQueryOutboundPortImplV1`은 `UserQueryRepositoryV1`을 주입받아 User entity를 Snapshot으로 변환한다.
- DynamoDB client 생성과 repository 구현은 `user-infra`가 담당한다.

## :user:domain:user-domain

- User, Role, Gender 및 사용자 핵심 정책을 관리한다.
- 다른 user 하위 모듈이나 타 BC를 의존하지 않는다.
- 기존 DynamoDB annotation/converter는 호환 대상으로 보되, 신규 AWS 전용 매핑 책임은 infra에 둔다.

## :user:wiring:user-wiring / :user:wiring:auth-wiring

- app, infra, export-infra, contract/export port와 외부 BC port를 컴파일 시점에 조립하는 composition root다.
- repository, service, client에 실제 의존성을 주입하며 `null` placeholder를 사용하지 않는다.
- adapters나 API DTO에 비즈니스 의존성을 역으로 주입하지 않는다.

## Deployment Mapping

- 일반 사용자 Lambda artifact: `:user:adapters:lambda-user-adapters`
- 인증 HTTP Lambda artifact: `:user:adapters:lambda-user-auth`
- Cognito 기본 trigger artifact: `:user:adapters:lambda-user-cognito`
- PostAuthentication artifact: `:user:adapters:lambda-user-cognito-postauth`
- PostConfirmation artifact: `:user:adapters:lambda-user-cognito-postconfirm`
- User HTTP stack: `infra/cfn/user/user.yml`
- Cognito stack: `infra/cfn/user/auth.yml`
