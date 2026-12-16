# Sonnet 5.5 전환 상태

- 기본 생성 모델: `global.anthropic.claude-sonnet-5-5` (서울에서 Global 추론 프로파일 사용).
- Sonnet 5.5에는 `thinking: disabled`를 전달하지 않는다. 기존 Sonnet 5 명시 설정에는 종전 처리를 유지한다.
- 기존 `MemeowhubAdminAuthSessionDeployPolicy`에 정확한 5.5 프로파일·모델 ARN의 호출과 계약 처리 권한, 기존 5 계약 삭제 권한을 추가했다. 관리형 정책을 추가로 붙이지 않았다. 최대 길이의 ArtifactBucketName 기준 정책 크기 추정치는 5,867자로 6,144자 이내다.
- IAM 스택 변경 세트는 위 정책 하나만 수정했으며 `UPDATE_COMPLETE`를 확인했다.
- 사용자 동의를 받아 5.5 계약 오퍼 `offer-5fu2rhus3byrs`를 등록했다. 최종 조회 상태는 `PENDING`이다. authorizationStatus는 `AUTHORIZED`, entitlementAvailability·regionAvailability는 `AVAILABLE`이다.
- `PENDING` 상태의 실제 Converse 요청은 `anthropic.claude-sonnet-5-5 is not available for this account`를 반환했다. 아직 호출 성공이 확인되지 않았다. 계약 처리 대기 상태만으로 별도의 계정 제한을 확정하지 않는다.
- 기존 Sonnet 5의 `DeleteFoundationModelAgreement`가 성공했고 `agreementAvailability.status=NOT_AVAILABLE`을 확인했다. Marketplace 계약 목록의 별도 검증은 `aws-marketplace:SearchAgreements` 권한 부족으로 수행하지 못했다.
- 사용자가 재배포를 보류했으므로 챗봇 스택·Lambda·운영 API는 배포하지 않았다. 기존 챗봇 스택은 삭제 완료 상태다. 재배포 사전 검사에서는 보존된 `DocumentBucket`, `VectorBucket`, `GuideIndex`의 import 필요가 확인됐다.

## 검증

- chatbot-infra: 7개 테스트 통과 (5.5 thinking 필드 회귀 검사 포함).
- 배포 흐름: 20 assertions 통과.
- 모델 선택: 34 assertions 통과.
- Lambda shadowJar 빌드 성공.
- `deploy-chatbot.ps1 -ResolveModelOnly`: 5.5 프로파일·대상 ARN 조회 성공.

## 계약 상태 재확인

```powershell
aws bedrock get-foundation-model-availability `
  --model-id anthropic.claude-sonnet-5-5 `
  --profile memeowhub-admin `
  --region ap-northeast-2 `
  --no-cli-pager
```

`AVAILABLE` 이후 실제 모델 호출을 별도로 확인해야 한다. `ERROR`이면 errorMessage를 확인한다. 완료 후에도 동일한 계정 접근 오류가 계속되면 AWS에 모델 ID, 리전, 발생 시각과 Request ID를 전달한다.

공식 문서: https://docs.aws.amazon.com/bedrock/latest/userguide/model-access.html
