# 현재 실행 경로

## 고객센터 기본 모델: Amazon Nova Lite

`deploy-chatbot.ps1`의 기본 생성 모델은 `apac.amazon.nova-lite-v1:0`이다. 기존 안내 KB와 `RetrieveAndGenerate` 경로를 유지하며 Java 코드는 모델 ID/ARN 환경변수로 동작한다. APAC 추론 프로파일은 서울 밖의 APAC 리전에서도 처리할 수 있다. 임베딩 모델 및 상품 검색 KB는 변경하지 않는다.

```powershell
.\scripts\deploy-chatbot.ps1 -DeployEnv dev -Region ap-northeast-2 -GenerationModelId apac.amazon.nova-lite-v1:0
```

모델 프로파일의 모든 대상 모델 ARN을 Lambda의 호출 권한에 반영하고 새 Lambda 버전을 발행해야 한다. CLI/CI에는 Nova Lite의 `bedrock:GetInferenceProfile` 및 `bedrock:GetFoundationModel` 조회 권한이 필요하다. `infra/cfn/gitaction/cfn.yml`의 해당 IAM 스택 변경을 반영한다. Amazon 모델에는 Anthropic 최초 이용 목적 제출과 Marketplace 계약 조회를 실행하지 않는다. 전환 후 `-VerifyOnly`로 실제 한국어 답변과 출처를 검증한다.

기존 Claude 계약 해지는 Nova Lite의 실제 API 검증 후 별도로 수행한다. `bedrock:DeleteFoundationModelAgreement`와 Marketplace 구독 취소 권한이 필요하며, 코드 변경만으로 구독은 취소되지 않는다.

## Anthropic 최초 이용 목적 API 제출

`chatbot/docs/model-access-use-case.example.json`을 복사한 후 `companyName`에 실제 회사명 또는 개발자명을, `industryOption`에 실제 업종을 입력한다. 나머지 서비스 URL·이용 대상·이용 목적도 사실에 맞게 확인한다. 입력 내용은 AWS에 제출되며 소스에 허위 정보나 기본 회사명을 자동으로 채우지 않는다.

```powershell
Copy-Item .\chatbot\docs\model-access-use-case.example.json "$env:TEMP\memeowhub-model-use-case.json"
notepad "$env:TEMP\memeowhub-model-use-case.json"
.\scripts\deploy-chatbot.ps1 -DeployEnv dev -Region ap-northeast-2 -GenerationModelId anthropic.claude-sonnet-5 -ModelAccessUseCaseFile "$env:TEMP\memeowhub-model-use-case.json" -SubmitModelAccessOnly
```

`SubmitModelAccessOnly`는 `PutUseCaseForModelAccess` 호출 후 Sonnet 5의 모델 이용 상태를 조회한다. 상품 KB·CFN 배포·빌드는 실행하지 않는다. 제출은 계정 공통 Anthropic 최초 이용 목적 등록이며, 모델별 계약 체결이나 AWS Sales의 별도 계정 접근 승인을 대체하지 않는다. `PENDING`이면 처리 완료를 기다리고, `NOT_AVAILABLE` 또는 계정 이용 제한이 계속되면 AWS Sales에 현재 상태와 오류를 전달한다. 약관 동의·Marketplace 구독은 자동 실행하지 않는다.

AWS CLI는 `put-use-case-for-model-access`를 지원하는 버전을 사용한다. `fileb://`로 BOM 없는 UTF-8 JSON을 전달하므로 CLI의 binary-format 설정에 영향을 받지 않는다. 실제 양식 내용은 콘솔에 출력하지 않고 제출용 임시 파일은 성공·실패 모두 정리한다.

실행 주체에는 `bedrock:PutUseCaseForModelAccess` (`Resource: "*"`)와 `bedrock:GetFoundationModelAvailability` 권한이 필요하다. `infra/cfn/gitaction/cfn.yml`의 `MemeowhubAdminAuthSessionDeployPolicy`에 제출 권한을 추가했으므로 해당 IAM 스택을 반영한 뒤 실행한다. 다른 Profile/역할을 사용한다면 그 실행 주체에도 같은 권한이 필요하며, Lambda 실행 역할에는 제출 권한이 필요하지 않다.

일반 배포 또는 `VerifyOnly`에도 `ModelAccessUseCaseFile`을 지정할 수 있다. 이 경우 이용 목적 제출 후 기존 배포·검증을 수행한다. 이미 배포된 환경은 먼저 제출 전용 모드로 상태를 확인하고, `AVAILABLE` 및 Playground 호출 성공 후 `-VerifyOnly`로 실제 답변을 검증한다.

공식 계약: [모델 접근 API 절차](https://docs.aws.amazon.com/bedrock/latest/userguide/model-access.html), [CLI blob 전달 방식](https://docs.aws.amazon.com/cli/latest/reference/bedrock/put-use-case-for-model-access.html).

상품 검색 요청은 CommerceCatalog의 전용 GET Handler에서 처리하고, 고객센터 메시지 Handler는 안내 응답만 생성한다. 상품 KB는 `chatbot-commerce-catalog-{env}` 전용 스택에서 관리하며, 안내 KB 및 색인 worker는 챗봇 스택에서 관리한다. 상세 구현·배포 계약은 [상품 검색 문서](../../commerce-catalog/docs/catalog-vector-search-design.md)와 [고객센터 API](chatbot-api-documentation.md)를 따른다.

## 모델 접근 승인 전 선배포

일반 배포는 모델 이용 상태를 조회하고, 접근 계약이 `NOT_AVAILABLE`, `PENDING`, `ERROR`이면 빌드·업로드·스택 변경 전에 중단한다. 기존 스택과 생성 모델 ID·ARN이 같으면 현재 API에 로그인 질문 2건을 보내 답변과 출처까지 먼저 검증한다. 상태 조회가 `AVAILABLE`이어도 실제 호출 실패는 배포 실패로 처리한다. Sonnet 5 접근 승인 전에 인프라만 준비하려면 `-InfrastructureOnly`를 명시한다.

```powershell
.\scripts\deploy-chatbot.ps1 -DeployEnv dev -Region ap-northeast-2 -GenerationModelId anthropic.claude-sonnet-5 -InfrastructureOnly
```

모델 ID·ARN 조회와 검증, 빌드, 스택 배포, 안내 문서 업로드, ingestion 완료 및 문서 검색 검증은 유지한다. 모델 변경이나 약관 동의는 실행하지 않는다. 배포된 GUIDE API는 모델 접근 승인 전까지 실패할 수 있으며, 선배포 완료는 답변 생성 성공을 의미하지 않는다. 모델 이용 상태 조회 자체의 권한 오류나 잘못된 모델 ID·ARN은 계속 오류로 처리한다.

`InfrastructureOnly`를 명시하면 모델 이용 승인 조회와 고객센터 답변 생성 검증을 모두 생략하고 인프라·문서 검색만 검증한다.

모델 접근 설정을 완료한 후에는 스택 재배포 없이 실제 답변과 출처를 검증한다. 별도 Profile 또는 StackName을 사용했다면 같은 값을 전달한다.

```powershell
.\scripts\deploy-chatbot.ps1 -DeployEnv dev -Region ap-northeast-2 -VerifyOnly
```

선배포 후 문서 동기화·검색만 다시 검증하려면 `-VerifyOnly -InfrastructureOnly`를 함께 사용한다. 일반 배포에서는 답변 생성을 항상 검증하며 자동으로 생략하지 않는다. 신규 스택 또는 모델 변경은 기존 API로 선택 모델을 검증할 수 없으므로 배포 후 실제 API 검증이 최종 기준이다. `ResolveModelOnly`는 모델 승인 미완료를 오류로 보고하는 진단 모드로 유지한다.

