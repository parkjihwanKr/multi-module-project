# 배포 스크립트를 실행하지 않고 모델 선택 함수만 검증한다. AWS 호출 없음.
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$scriptPath = Join-Path $PSScriptRoot '../../scripts/deploy-chatbot.ps1'
$tokens = $null
$errors = $null
$ast = [System.Management.Automation.Language.Parser]::ParseFile((Resolve-Path $scriptPath).Path, [ref]$tokens, [ref]$errors)
if (@($errors).Count -gt 0) { throw ($errors | Out-String) }
$function = $ast.Find({ param($node) $node -is [System.Management.Automation.Language.FunctionDefinitionAst] -and $node.Name -eq 'Get-ChatbotDeploymentModelSettings' }, $true)
Invoke-Expression $function.Extent.Text
$availabilityFunction = $ast.Find({ param($node) $node -is [System.Management.Automation.Language.FunctionDefinitionAst] -and $node.Name -eq 'Test-ChatbotFoundationModelAvailability' }, $true)
Invoke-Expression $availabilityFunction.Extent.Text
$script:checks = 0
function Assert-Result([bool]$Condition) {
  if (-not $Condition) { throw '모델 선택 회귀 검증 실패' }
  $script:checks++
}
function Assert-Rejected([scriptblock]$Action, [string]$Expected) {
  $failure = ''
  try { & $Action } catch { $failure = $_.Exception.Message }
  Assert-Result ($failure.Contains($Expected))
}
function Get-ChatbotOptionalAwsJson {
  param($Arguments, $MissingPattern)
  $script:reads++
  if ($script:denyRead) { throw 'AccessDenied' }
  if ($Arguments -contains 'get-foundation-model-availability') { return $script:availability }
  return $script:existing
}
function Read-Host {
  param([string]$Prompt)
  $script:prompts++
  if ($script:denyPrompt) { throw 'NonInteractive' }
  return $script:inputModelId
}
$script:prompts = 0
$script:denyPrompt = $false
$script:inputModelId = '  global.anthropic.claude-sonnet-5  '
$script:denyRead = $false
$script:reads = 0
$script:existing = [PSCustomObject]@{ Stacks = @([PSCustomObject]@{ Parameters = @(
  [PSCustomObject]@{ ParameterKey = 'GenerationModelId'; ParameterValue = 'global.anthropic.claude-sonnet-5' },
  [PSCustomObject]@{ ParameterKey = 'GenerationModelArn'; ParameterValue = 'previous-model-arn' }
) }) }
$model = Get-ChatbotDeploymentModelSettings -TargetStack 'test'
Assert-Result ($model.Id -eq 'global.anthropic.claude-sonnet-5')
Assert-Result ($model.Arn -eq 'previous-model-arn')
Assert-Result ($script:reads -eq 1)
Assert-Result ($script:prompts -eq 0)

$script:existing = $null
$script:reads = 0
$model = Get-ChatbotDeploymentModelSettings -ModelId 'global.anthropic.claude-sonnet-5' -TargetStack 'test'
Assert-Result ($model.Id -eq 'global.anthropic.claude-sonnet-5')
Assert-Result ($model.Arn -eq '')
Assert-Result ($script:reads -eq 0)
Assert-Result ($script:prompts -eq 0)
$model = Get-ChatbotDeploymentModelSettings -TargetStack 'test'
Assert-Result ($model.Id -eq 'global.anthropic.claude-sonnet-5')
Assert-Result ($model.Arn -eq '')
Assert-Result ($script:prompts -eq 1)
$script:existing = [PSCustomObject]@{ Stacks = @([PSCustomObject]@{ Parameters = @() }) }
$model = Get-ChatbotDeploymentModelSettings -TargetStack 'test'
Assert-Result ($model.Id -eq 'global.anthropic.claude-sonnet-5')
$script:inputModelId = '   '
Assert-Rejected { Get-ChatbotDeploymentModelSettings -TargetStack 'test' } '생성 모델 ID가 비어'
$script:denyPrompt = $true
Assert-Rejected { Get-ChatbotDeploymentModelSettings -TargetStack 'test' } '비대화형 실행에서는 -GenerationModelId'
Assert-Rejected { Get-ChatbotDeploymentModelSettings -ModelArn 'some-arn' -TargetStack 'test' } 'GenerationModelId도 함께'
$script:denyRead = $true
Assert-Rejected { Get-ChatbotDeploymentModelSettings -TargetStack 'test' } 'AccessDenied'
$parameter = $ast.ParamBlock.Parameters | Where-Object { $_.Name.VariablePath.UserPath -eq 'GenerationModelId' }
Assert-Result ($parameter.DefaultValue.Value -eq 'apac.amazon.nova-lite-v1:0')
$script:denyRead = $false
$script:availability = [pscustomobject]@{
  authorizationStatus = 'AUTHORIZED'; entitlementAvailability = 'AVAILABLE'
  regionAvailability = 'AVAILABLE'; agreementAvailability = [pscustomobject]@{ status = 'AVAILABLE' }
}
Test-ChatbotFoundationModelAvailability -ModelId 'anthropic.claude-sonnet-5'
Assert-Result ($script:availability.entitlementAvailability -eq 'AVAILABLE')
foreach ($field in @('authorizationStatus', 'entitlementAvailability', 'regionAvailability')) {
  $previous = $script:availability.$field
  $script:availability.$field = 'NOT_AVAILABLE'
  Assert-Rejected { Test-ChatbotFoundationModelAvailability -ModelId 'anthropic.claude-sonnet-5' } '현재 계정'
  $script:availability.$field = $previous
}
$script:availability.agreementAvailability.status = 'PENDING'
Assert-Rejected { Test-ChatbotFoundationModelAvailability -ModelId 'anthropic.claude-sonnet-5' } '모델 진단을 중단'
$script:availability.agreementAvailability.status = 'NOT_AVAILABLE'
Assert-Rejected { Test-ChatbotFoundationModelAvailability -ModelId 'anthropic.claude-sonnet-5' } '모델 접근 계약이 설정되지 않았습니다'
$script:availability.agreementAvailability.status = 'ERROR'
Assert-Rejected { Test-ChatbotFoundationModelAvailability -ModelId 'anthropic.claude-sonnet-5' } '계약 처리에 실패'
$script:denyRead = $true
Assert-Rejected { Test-ChatbotFoundationModelAvailability -ModelId 'anthropic.claude-sonnet-5' } 'GetFoundationModelAvailability'

# 선배포는 모델 ID·ARN 검증을 유지하면서 계정 이용 승인 조회만 생략한다.
$resolver = $ast.Find({ param($node) $node -is [System.Management.Automation.Language.FunctionDefinitionAst] -and $node.Name -eq 'Resolve-ChatbotGenerationModel' }, $true)
Invoke-Expression $resolver.Extent.Text
function Invoke-ChatbotAws {
  param([string[]]$Arguments)
  if ($Arguments[1] -ne 'get-foundation-model') { throw '예상하지 못한 모델 호출' }
  return (@{ modelDetails = @{
    modelId = 'anthropic.claude-sonnet-5'
    modelArn = 'arn:aws:bedrock:ap-northeast-2::foundation-model/anthropic.claude-sonnet-5'
    inferenceTypesSupported = @('ON_DEMAND')
  } } | ConvertTo-Json -Depth 5)
}
$script:denyRead = $false
$script:availability.agreementAvailability.status = 'NOT_AVAILABLE'
$script:reads = 0
$resolved = Resolve-ChatbotGenerationModel -ModelId 'anthropic.claude-sonnet-5' -SourceRegion 'ap-northeast-2' -SkipAvailabilityCheck
Assert-Result ($resolved.Id -eq 'anthropic.claude-sonnet-5')
Assert-Result ($script:reads -eq 0)
Assert-Rejected { Resolve-ChatbotGenerationModel -ModelId 'anthropic.claude-sonnet-5' -SourceRegion 'ap-northeast-2' } '모델 접근 계약이 설정되지 않았습니다'
Assert-Rejected { Resolve-ChatbotGenerationModel -ModelId 'anthropic.claude-sonnet-5' -SourceRegion 'us-east-1' -SkipAvailabilityCheck } '호출 리전 또는 ID가 일치하지 않습니다'
Assert-Rejected { Resolve-ChatbotGenerationModel -ModelId 'anthropic.claude-sonnet-5' -ModelArn 'invalid' -SourceRegion 'ap-northeast-2' -SkipAvailabilityCheck } 'AWS에서 조회한 ARN과 다릅니다'
$resolved = Resolve-ChatbotGenerationModel -ModelId 'anthropic.claude-sonnet-5' -SourceRegion 'ap-northeast-2' -AllowUnavailable
Assert-Result (-not $resolved.GenerationAvailable)
foreach ($status in @('PENDING', 'ERROR')) {
  $script:availability.agreementAvailability.status = $status
  Assert-Result (-not (Resolve-ChatbotGenerationModel -ModelId 'anthropic.claude-sonnet-5' -SourceRegion 'ap-northeast-2' -AllowUnavailable).GenerationAvailable)
}
$script:availability.agreementAvailability.status = 'AVAILABLE'
Assert-Result (Resolve-ChatbotGenerationModel -ModelId 'anthropic.claude-sonnet-5' -SourceRegion 'ap-northeast-2' -AllowUnavailable).GenerationAvailable
# Nova Lite 프로파일은 목적지 ARN을 모두 보존하고 Marketplace 계약 조회를 하지 않는다.
$script:novaTargets = @(
  'arn:aws:bedrock:ap-northeast-1::foundation-model/amazon.nova-lite-v1:0',
  'arn:aws:bedrock:ap-northeast-2::foundation-model/amazon.nova-lite-v1:0'
)
function Invoke-ChatbotAws {
  param([string[]]$Arguments)
  if ($Arguments[1] -eq 'get-foundation-model') {
    return (@{ modelDetails = @{
      modelId = 'amazon.nova-lite-v1:0'
      modelArn = 'arn:aws:bedrock:ap-northeast-2::foundation-model/amazon.nova-lite-v1:0'
      inferenceTypesSupported = @('ON_DEMAND')
    } } | ConvertTo-Json -Depth 5)
  }
  if ($Arguments[1] -ne 'get-inference-profile') { throw '예상하지 못한 모델 호출' }
  return (@{
    inferenceProfileId = 'apac.amazon.nova-lite-v1:0'
    inferenceProfileArn = 'arn:aws:bedrock:ap-northeast-2:123456789012:inference-profile/apac.amazon.nova-lite-v1:0'
    status = 'ACTIVE'; type = 'SYSTEM_DEFINED'
    models = @($script:novaTargets | ForEach-Object { @{ modelArn = $_ } })
  } | ConvertTo-Json -Depth 5)
}
$script:reads = 0
$script:denyRead = $true
$resolved = Resolve-ChatbotGenerationModel -ModelId 'apac.amazon.nova-lite-v1:0' -SourceRegion 'ap-northeast-2'
Assert-Result ($resolved.ResourceArns.Count -eq 3)
Assert-Result ($resolved.ResourceArns -contains $script:novaTargets[1])
Assert-Result ($resolved.GenerationAvailable)
Assert-Result ($script:reads -eq 0)
$resolved = Resolve-ChatbotGenerationModel -ModelId 'amazon.nova-lite-v1:0' -SourceRegion 'ap-northeast-2'
Assert-Result ($resolved.Id -eq 'amazon.nova-lite-v1:0')
Assert-Result ($script:reads -eq 0)
Assert-Rejected { Resolve-ChatbotGenerationModel -ModelId 'amazon.nova-pro-v1:0' -SourceRegion 'ap-northeast-2' } 'Nova Lite 또는 Claude'
$script:novaTargets = @('arn:aws:bedrock:ap-northeast-2::foundation-model/amazon.nova-pro-v1:0')
Assert-Rejected { Resolve-ChatbotGenerationModel -ModelId 'apac.amazon.nova-lite-v1:0' -SourceRegion 'ap-northeast-2' } '유효한 Nova Lite'
Write-Host "모델 선택 회귀 테스트 통과: $script:checks assertions (AWS 호출 없음)"
