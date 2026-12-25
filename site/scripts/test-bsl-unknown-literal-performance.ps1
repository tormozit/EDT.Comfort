# Без -BaselineMain замеряет текущий plugin/bin. С -BaselineMain сравнивает два готовых артефакта.
param(
    [string]$Main,
    [string]$BaselineMain,
    [string]$BundleProfile,
    [ValidateRange(1, 1000)] [int]$Warmup = 30,
    [ValidateRange(1, 1000)] [int]$Samples = 60
)

$ErrorActionPreference = 'Stop'
$runner = Join-Path $PSScriptRoot 'test-bsl-column-diagnostics.ps1'

function Invoke-LiteralBenchmark([string]$Artifact) {
    $options = @{ TestArguments = @('unknown-literal-benchmark', "$Warmup", "$Samples") }
    if ($Artifact) { $options.Main = $Artifact }
    if ($BundleProfile) { $options.BundleProfile = $BundleProfile }
    $output = @(& $runner @options)
    if ($LASTEXITCODE -ne 0) { throw "Проверка завершилась с кодом $LASTEXITCODE`n$($output -join "`n")" }
    $summary = @($output | Where-Object { $_ -like 'BENCHMARK *' })
    if ($summary.Count -ne 1 -or $summary[0] -notmatch '^BENCHMARK passes=(\d+) totalUs=(\d+) formalKeysUs=(\d+) output=(.+)$') {
        throw "Нет результата замера.`n$($output -join "`n")"
    }
    [pscustomobject]@{
        Artifact = if ($Artifact) { (Resolve-Path -LiteralPath $Artifact).Path } else { 'plugin/bin' }
        Samples = [int]$Matches[1]
        MedianTotalUs = [long]$Matches[2]
        MedianFormalKeysUs = [long]$Matches[3]
        Logs = $Matches[4]
    }
}

$baseline = if ($BaselineMain) { Invoke-LiteralBenchmark $BaselineMain }
$candidate = Invoke-LiteralBenchmark $Main
if ($null -eq $baseline) {
    $candidate
    return
}

[pscustomobject]@{
    BaselineArtifact = $baseline.Artifact
    CandidateArtifact = $candidate.Artifact
    WarmupPerArtifact = $Warmup
    SamplesPerArtifact = $candidate.Samples
    BaselineMedianTotalUs = $baseline.MedianTotalUs
    CandidateMedianTotalUs = $candidate.MedianTotalUs
    TotalDeltaUs = $candidate.MedianTotalUs - $baseline.MedianTotalUs
    BaselineMedianFormalKeysUs = $baseline.MedianFormalKeysUs
    CandidateMedianFormalKeysUs = $candidate.MedianFormalKeysUs
    FormalKeysDeltaUs = $candidate.MedianFormalKeysUs - $baseline.MedianFormalKeysUs
    BaselineLogs = $baseline.Logs
    CandidateLogs = $candidate.Logs
}
