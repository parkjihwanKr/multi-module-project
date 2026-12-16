# MeMeowHub 백엔드 빌드·배포 및 운영 확인

[백엔드 현행 정리](backend-overview.md)

## 로컬 빌드와 테스트

백엔드 저장소 루트에서 JDK 17을 준비하고 Gradle Wrapper를 사용한다. 아래는 Windows PowerShell 예시다. Bash에서는 `./gradlew`를 사용한다. 라이브러리 해석에는 Maven Central 또는 접근 가능한 Gradle 캐시가 필요하다. [Gradle 공통 설정](../build.gradle) · [Gradle Wrapper](../gradle/wrapper/gradle-wrapper.properties)

```powershell
.\gradlew.bat --version
.\gradlew.bat projects
.\gradlew.bat :commerce-catalog:app:commerce-catalog-app:test
.\gradlew.bat :cart:adapters:lambda-cart-adapters:layeredLambdaZip
```

`projects`로 모듈 이름을 확인하고, 변경한 모듈의 `test`를 먼저 실행한다. 카탈로그 예시는 해당 모듈의 애플리케이션 단위 테스트를 실행한다. Cart 패키징 태스크와 Gradle 경로는 아티팩트 빌드 워크플로에서도 사용한다. [카탈로그 테스트 설정](../commerce-catalog/app/commerce-catalog-app/build.gradle) · [Cart 빌드 워크플로](../.github/workflows/cart-adapters.yml)

## Lambda 패키징과 배포

| 단계 | 확인 위치 |
| --- | --- |
| 패키징 | `layeredLambdaZip`은 대상 어댑터의 `build/distributions/`에 함수 `lambda-layered.zip`과 의존성 Layer `lambda-layered.zip.layer.zip`을 만든다. 함수 ZIP은 `lib/`에 Handler와 라이브러리를 넣고, Layer는 `java/lib/`에 AWS 라이브러리를 넣는다. |
| 업로드 | Cart·Product 등 어댑터 워크플로가 GitHub Actions에서 JDK와 AWS 역할을 설정하고 빌드 결과를 S3 아티팩트 경로에 업로드한다. Cart는 릴리스 태그와 브랜치 빌드에 다른 경로를 사용한다. 워크플로의 패키징 단계는 `-x test`로 실행되므로 테스트 결과는 별도 실행 기록을 확인한다. |
| 스택 반영 | 모듈별 `cfn-setup-*.yml`과 `scripts/deploy-*.ps1`에서 배포 환경, 템플릿, S3 아티팩트 키와 스택 입력을 확인한다. Product 워크플로는 User와 File, Notification 등 선행 스택 출력을 읽어 입력을 구성한다. |
| 운영 확인 | CloudFormation 스택 이벤트로 배포 결과를 확인하고 해당 환경에서 API Mapping, 함수 버전 또는 별칭, Layer 연결, 큐 이벤트 매핑을 확인한다. 템플릿별로 패키징·배포 옵션이 달라 해당 스택이 실제 참조하는 키를 확인한다. |

[Layer 태스크](../gradle/lambda-layer.gradle) · [공용 업로드 스크립트](../scripts/upload-layered-lambda.sh) · [Product 아티팩트 워크플로](../.github/workflows/product-adapters.yml) · [Product 스택 워크플로](../.github/workflows/cfn-setup-product.yml) · [CloudFormation 템플릿](../infra/cfn/)

## 배포 확인 순서

1. **스택과 설정** — 대상 환경의 스택 상태와 최근 이벤트, 공통 Config 출력, 각 도메인의 API Mapping 및 인증 연결을 확인한다. 일반·Burst·비용 최적화 템플릿은 사용하려는 환경의 스택 이름과 라우팅 설정으로 구분한다.
2. **HTTP 계약** — 공개 카탈로그 조회, 로그인 후 내 정보 조회 등 대상 환경에서 허용된 요청으로 공개·보호 경로를 확인한다. 상태 코드와 응답 본문은 [백엔드 API 명세](backend-api-spec.md)와 대조한다. [OpenAPI 실행 방법](openapi/README.md)
3. **비동기 경로** — 주문 접수나 파일 후속 처리처럼 비동기로 진행되는 작업은 접수 응답과 최종 상태를 각각 확인한다. 처리 지연이 있으면 관련 Lambda 로그, SQS 적체 및 DLQ, 도메인의 Outbox·접수 상태를 대조한다. 재처리 전에는 기존 업무 결과가 이미 반영됐는지 확인한다.
4. **타임세일과 경로 전환** — 전용 스택을 사용하면 준비 상태와 현재 경로를 확인한다. 전환 후 신규 접수와 기존 요청의 상태 조회가 각각 의도한 경로로 가는지 확인한다. [타임세일 운영 절차](../scripts/time-sale/README.md) · [이모지 주문 전환 절차](../scripts/burst-best-practice-emoji-item/README.md)

이 문서의 기준은 저장소 구성이다. CloudFormation 변경 이력, 배포된 아티팩트 버전, 운영 API·큐·로그 상태는 대상 AWS 환경에서 확인한다. [AWS 인프라 상세](aws-infrastructure.md)
