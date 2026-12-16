# 기본 배포 전체 경로를 실행하되 AWS·빌드·상품 KB 배포는 모두 모의한다.
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$script:projectRootForTest = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
. (Join-Path $PSScriptRoot 'post-deploy.ps1')
$script:testDirectory = Join-Path $script:projectRootForTest ('build/chatbot-flow-test/' + [Guid]::NewGuid().ToString('N'))
[IO.Directory]::CreateDirectory($script:testDirectory) | Out-Null
$script:testJar = Join-Path $script:testDirectory 'mock.jar'
[IO.File]::WriteAllText($script:testJar, 'mock')
$script:checks = 0
function Assert-Flow([bool]$Condition, [string]$Message) {
  if (-not $Condition) { throw "배포 흐름 검증 실패: $Message" }
  $script:checks++
}
function aws { throw '실제 AWS 호출은 금지됩니다.' }
function Invoke-ProductForTest { $script:steps.Add('product') }
function Invoke-PrepareForTest {
  param([string[]]$Arguments)
  $output = $Arguments[[Array]::IndexOf($Arguments, '--output') + 1]
  [IO.Directory]::CreateDirectory($output) | Out-Null
  [IO.File]::WriteAllText((Join-Path $output 'deployment-template.json'), '{}')
  $script:steps.Add('prepare')
  $global:LASTEXITCODE = 0
}
function Invoke-BuildForTest {
  $script:steps.Add('build')
  $global:LASTEXITCODE = 0
}
function Invoke-AwsForTest {
  param([string[]]$Arguments)
  $operation = $Arguments[1]
  $script:steps.Add($operation)
  switch ($operation) {
    'validate-template' { return 'mock template' }
    'get-foundation-model' {
      return (@{ modelDetails = @{
        modelId = 'anthropic.claude-sonnet-5'
        modelArn = 'arn:aws:bedrock:ap-northeast-2::foundation-model/anthropic.claude-sonnet-5'
        inferenceTypesSupported = @('ON_DEMAND')
      } } | ConvertTo-Json -Depth 5)
    }
    'describe-table' { return '{"Table":{"StreamSpecification":{"StreamEnabled":true,"StreamViewType":"NEW_AND_OLD_IMAGES"},"LatestStreamArn":"mock-stream"}}' }
    'get-bucket-location' { return '{"LocationConstraint":"ap-northeast-2"}' }
    'cp' { return }
    'put-use-case-for-model-access' { return }
    'deploy' { return 'mock deploy complete' }
    'describe-stacks' {
      if ($Arguments -contains 'text') { return 'J9ZR7ZGWXF' }
      return 'mock outputs'
    }
    default { throw "모의하지 않은 AWS 명령: $($Arguments -join ' ')" }
  }
}
function Get-JsonForTest {
  param([string[]]$Arguments, [string]$MissingPattern)
  $operation = $Arguments[1]
  $script:steps.Add($operation)
  switch ($operation) {
    'describe-stacks' {
      $outputs = @{
        CommerceCatalogKnowledgeBaseId = 'J9ZR7ZGWXF'; CommerceCatalogDataSourceId = 'SOURCE1234'
        CommerceCatalogDocumentBucket = 'commerce-catalog-bucket'; GuideKnowledgeBaseId = 'GUIDE12345'
        GuideDataSourceId = 'GUIDESRC12'; DocumentBucket = 'guide-bucket'
        ApiEndpoint = 'https://abc123.execute-api.ap-northeast-2.amazonaws.com'
      }
      if ($script:missingStack) { return $null }
      return [pscustomobject]@{ Stacks = @([pscustomobject]@{ Parameters = @(
        [pscustomobject]@{ ParameterKey = 'GenerationModelId'; ParameterValue = $script:existingModel },
        [pscustomobject]@{ ParameterKey = 'GenerationModelArn'; ParameterValue = 'arn:aws:bedrock:ap-northeast-2::foundation-model/anthropic.claude-sonnet-5' }
      ); Outputs = @(
        $outputs.GetEnumerator() | ForEach-Object { [pscustomobject]@{ OutputKey = $_.Key; OutputValue = $_.Value } }
      ) }) }
    }
    'get-foundation-model-availability' {
      return [pscustomobject]@{
        modelId = 'anthropic.claude-sonnet-5'; authorizationStatus = 'AUTHORIZED'
        entitlementAvailability = 'AVAILABLE'; regionAvailability = 'AVAILABLE'
        agreementAvailability = [pscustomobject]@{ status = $script:agreement }
      }
    }
    'list-ingestion-jobs' { return [pscustomobject]@{ ingestionJobSummaries = @() } }
    'start-ingestion-job' { return [pscustomobject]@{ ingestionJob = [pscustomobject]@{ ingestionJobId = 'job' } } }
    'get-ingestion-job' { return [pscustomobject]@{ ingestionJob = [pscustomobject]@{ status = 'COMPLETE'; statistics = [pscustomobject]@{ numberOfDocumentsFailed = 0 } } } }
    'retrieve' { return [pscustomobject]@{ retrievalResults = @([pscustomobject]@{ metadata = [pscustomobject]@{ title = '이용 안내' } }) } }
    default { throw "모의하지 않은 AWS 조회: $operation" }
  }
}
function Invoke-RestMethod {
  param($Method, $Uri, $ContentType, $Body, $TimeoutSec)
  $script:steps.Add('http')
  if ($script:runtimeDenied) { throw 'CHATBOT-GUIDE-FAILED: not available for this account' }
  return [pscustomobject]@{ ok = $true; data = [pscustomobject]@{ kind = 'GUIDE'; answer = '카카오로 로그인해 주세요.'; sources = @('이용 안내') } }
}

$scriptPath = Join-Path $script:projectRootForTest 'scripts/deploy-chatbot.ps1'
$source = [IO.File]::ReadAllText($scriptPath, [Text.Encoding]::UTF8)
$tokens = $null; $errors = $null
$ast = [Management.Automation.Language.Parser]::ParseInput($source, [ref]$tokens, [ref]$errors)
if ($errors.Count -gt 0) { throw ($errors | Out-String) }
# 함수의 AWS 경계와 외부 프로세스만 대체하고 분기·스택 배포·후속 검증 코드는 그대로 실행한다.
foreach ($name in @('Invoke-ChatbotAws', 'Get-ChatbotOptionalAwsJson', 'Test-ChatbotDeploymentState')) {
  $node = $ast.Find({ param($n) $n -is [Management.Automation.Language.FunctionDefinitionAst] -and $n.Name -eq $name }, $true)
  $replacement = switch ($name) {
    'Invoke-ChatbotAws' { 'function Invoke-ChatbotAws { param([string[]]$Arguments) Invoke-AwsForTest -Arguments $Arguments }' }
    'Get-ChatbotOptionalAwsJson' { 'function Get-ChatbotOptionalAwsJson { param([string[]]$Arguments, [string]$MissingPattern) Get-JsonForTest @PSBoundParameters }' }
    'Test-ChatbotDeploymentState' { 'function Test-ChatbotDeploymentState { param($TargetStack, $EnvironmentName, $TargetRegion) $script:steps.Add("state-check") }' }
  }
  $source = $source.Replace($node.Extent.Text, $replacement)
}
$source = $source.Replace('(Resolve-Path -LiteralPath (Join-Path $PSScriptRoot "..")).Path', '$script:projectRootForTest')
$source = $source.Replace("& (Join-Path `$projectRoot 'scripts/deploy-chatbot-commerce-catalog-kb.ps1') @commerceCatalogArguments", 'Invoke-ProductForTest')
$source = $source.Replace('& $PythonExecutable @prepareArguments', 'Invoke-PrepareForTest -Arguments $prepareArguments')
$source = $source.Replace('& (Join-Path $projectRoot "gradlew.bat") @gradleArguments', 'Invoke-BuildForTest')
$source = $source.Replace('Join-Path $projectRoot "chatbot/adapters/lambda/build/libs/chatbot-adapters-$LibVersion.jar"', '$script:testJar')
$run = [scriptblock]::Create($source)
$script:missingStack = $false
$script:existingModel = 'anthropic.claude-sonnet-5'
$script:runtimeDenied = $false
foreach ($status in @('NOT_AVAILABLE', 'PENDING', 'AVAILABLE')) {
  $script:agreement = $status
  $script:steps = [Collections.Generic.List[string]]::new()
  $failure = ''
  try { & $run -GenerationModelId 'anthropic.claude-sonnet-5' -DeployEnv dev -Region ap-northeast-2 } catch { $failure = $_.Exception.Message }
  if ($status -ne 'AVAILABLE') {
    Assert-Flow ($failure.Contains('접근 계약 확인 실패')) "$status : 승인 전 일반 배포 차단"
    Assert-Flow (-not $script:steps.Contains('build') -and -not $script:steps.Contains('deploy')) '승인 전 빌드·배포 중단'
    continue
  }
  Assert-Flow ($failure -eq '') '사용 가능한 모델 배포 성공'
  Assert-Flow ($script:steps.Contains('deploy')) "$status : 기본 명령으로 스택 배포 도달"
  Assert-Flow ($script:steps.IndexOf('build') -lt $script:steps.IndexOf('deploy')) '빌드 후 배포'
  Assert-Flow ($script:steps.IndexOf('deploy') -lt $script:steps.IndexOf('start-ingestion-job')) '배포 후 동기화'
  Assert-Flow ($script:steps.Contains('retrieve')) '안내 문서 검색 검증'
  $httpCalls = @($script:steps | Where-Object { $_ -eq 'http' }).Count
  Assert-Flow ($httpCalls -eq 6) '배포 전후 실제 생성 검증'
  Assert-Flow ($script:steps.IndexOf('http') -lt $script:steps.IndexOf('build')) '실제 생성 호출 후 빌드'
}

# 상태 조회가 AVAILABLE이어도 실제 런타임에서 거부되면 스택을 변경하지 않는다.
$script:agreement = 'AVAILABLE'
$script:runtimeDenied = $true
$script:steps = [Collections.Generic.List[string]]::new()
$failure = ''
try { & $run -GenerationModelId 'anthropic.claude-sonnet-5' -DeployEnv dev -Region ap-northeast-2 } catch { $failure = $_.Exception.Message }
Assert-Flow ($failure.Contains('not available for this account')) '실제 계정 접근 거부 원인 보존'
Assert-Flow (-not $script:steps.Contains('prepare') -and -not $script:steps.Contains('build') -and -not $script:steps.Contains('deploy') -and -not $script:steps.Contains('cp')) '실제 생성 실패 시 준비·빌드·업로드·배포 중단'

$script:steps = [Collections.Generic.List[string]]::new()
& $run -GenerationModelId 'anthropic.claude-sonnet-5' -DeployEnv dev -Region ap-northeast-2 -InfrastructureOnly
Assert-Flow ($script:steps.Contains('deploy') -and $script:steps.Contains('retrieve')) '명시적인 인프라 선배포 유지'
Assert-Flow (-not $script:steps.Contains('http')) '명시적인 인프라 선배포에서만 생성 생략'
$script:runtimeDenied = $false

foreach ($scenario in @('new-stack', 'changed-model')) {
  $script:missingStack = $scenario -eq 'new-stack'
  $script:existingModel = 'previous-model'
  $script:steps = [Collections.Generic.List[string]]::new()
  function Get-ChatbotOptionalAwsJson { param($Arguments, $MissingPattern) Get-JsonForTest @PSBoundParameters }
  Test-ChatbotExistingGeneration -TargetStack test -ModelId 'anthropic.claude-sonnet-5' -ModelArn 'arn:aws:bedrock:ap-northeast-2::foundation-model/anthropic.claude-sonnet-5' -EnvironmentName dev
  Assert-Flow (-not $script:steps.Contains('http')) "$scenario : 이전 모델·신규 스택을 잘못 검증하지 않음"
}
$script:missingStack = $false
$script:existingModel = 'anthropic.claude-sonnet-5'
Write-Host "기본 배포 전체 흐름 테스트 통과: $script:checks assertions (AWS/빌드/HTTP 실제 호출 없음)"

# 이미 배포된 환경은 이용 목적만 제출하고 빌드·CFN·상품 KB를 건드리지 않는다.
$useCaseFile = Join-Path $script:testDirectory 'use-case.json'
[IO.File]::WriteAllText($useCaseFile, (@{
  companyName = '테스트 개발자'; companyWebsite = 'https://example.com'; intendedUsers = '1'
  industryOption = 'Other'; otherIndustryOption = 'Commerce'; useCases = '테스트 이용 안내'
} | ConvertTo-Json), [Text.UTF8Encoding]::new($false))
$script:agreement = 'NOT_AVAILABLE'
$script:steps = [Collections.Generic.List[string]]::new()
& $run -GenerationModelId 'anthropic.claude-sonnet-5' -ModelAccessUseCaseFile $useCaseFile -SubmitModelAccessOnly
Assert-Flow ($script:steps.Contains('put-use-case-for-model-access')) '최초 이용 목적 제출'
Assert-Flow ($script:steps.Contains('get-foundation-model-availability')) '제출 후 접근 상태 조회'
Assert-Flow (-not $script:steps.Contains('deploy') -and -not $script:steps.Contains('build') -and -not $script:steps.Contains('product')) '제출 전용 모드의 인프라 불변'
Write-Host "이용 목적 제출 포함 배포 흐름 테스트 통과: $script:checks assertions"
