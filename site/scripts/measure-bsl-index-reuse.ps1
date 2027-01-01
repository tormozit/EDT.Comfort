param(
    [string]$LogPath = (Join-Path $PSScriptRoot '../../.tmp/temp-logs/bsl-index-builds.log'),
    [ValidateRange(1, 1000)]
    [int]$Top = 15
)

$ErrorActionPreference = 'Stop'
$pattern = 'index=(?<index>\S+) consumer=(?<consumer>\S+) resourceId=(?<resource>-?\d+) parseId=(?<parse>-?\d+) scopeId=(?<scopeId>-?\d+) status=(?<status>\w+) elapsedNs=\d+ selfNs=(?<self>\d+) size=-?\d+ thread=\d+ scope=(?<scope>\S+) module=(?<module>.*)$'
$rows = @{}
$incomplete = 0
$unversioned = 0

foreach ($line in [IO.File]::ReadLines((Resolve-Path -LiteralPath $LogPath).Path, [Text.Encoding]::UTF8)) {
    if ($line -notmatch $pattern) {
        continue
    }
    if ($Matches.status -ne 'ok') {
        $incomplete++
        continue
    }
    if ($Matches.resource -eq '0' -or $Matches.parse -eq '0') {
        $unversioned++
        continue
    }
    $key = "$($Matches.resource)/$($Matches.parse)/$($Matches.scopeId)/$($Matches.index)"
    $entry = $rows[$key]
    if ($null -eq $entry) {
        $entry = [pscustomobject]@{
            Index = $Matches.index
            Module = $Matches.module
            Scope = $Matches.scope
            Consumers = [Collections.Generic.HashSet[string]]::new([StringComparer]::Ordinal)
            Builds = 0
            SelfNs = 0L
            RepeatNs = 0L
        }
        $rows[$key] = $entry
    }
    $duration = [long]$Matches.self
    if ($entry.Builds -gt 0) {
        $entry.RepeatNs += $duration
    }
    $entry.Builds++
    $entry.SelfNs += $duration
    $null = $entry.Consumers.Add($Matches.consumer)
}

$groups = @($rows.Values)
$syntax = @($groups | Where-Object { $_.Index -notlike 'plan-*' })
$plans = @($groups | Where-Object { $_.Index -like 'plan-*' })

function Show-IndexTotals($Groups) {
    $Groups | Group-Object Index | ForEach-Object {
        $sameSnapshot = @($_.Group | Where-Object Builds -gt 1)
        $differentConsumers = @($sameSnapshot | Where-Object { $_.Consumers.Count -gt 1 })
        [pscustomobject]@{
            Index = $_.Name
            Builds = [long]($_.Group | Measure-Object Builds -Sum).Sum
            Rebuilds = [long]($sameSnapshot | Measure-Object Builds -Sum).Sum - $sameSnapshot.Count
            SharedScopes = $differentConsumers.Count
            SelfMs = [math]::Round(($_.Group | Measure-Object SelfNs -Sum).Sum / 1e6, 3)
            RepeatMs = [math]::Round(($_.Group | Measure-Object RepeatNs -Sum).Sum / 1e6, 3)
        }
    } | Sort-Object RepeatMs -Descending | Format-Table -AutoSize
}

Write-Output "Excluded incomplete builds: $incomplete. Excluded builds without a parse snapshot: $unversioned."
Write-Output 'Syntax indexes. RepeatMs estimates work after the first completed build for the same scope and parse snapshot.'
Show-IndexTotals $syntax
Write-Output 'Semantic and specialized plans. RepeatMs is observed work, not an estimate of reusable work.'
Show-IndexTotals $plans
Write-Output "Top $Top repeated syntax builds by scope."
$syntax | Where-Object Builds -gt 1 | Sort-Object RepeatNs -Descending | Select-Object -First $Top -Property @(
    'Index', 'Builds', @{Name='RepeatMs'; Expression={ [math]::Round($_.RepeatNs / 1e6, 3) }},
    @{Name='Consumers'; Expression={ ($_.Consumers | Sort-Object) -join ', ' }}, 'Scope', 'Module'
) | Format-Table -AutoSize -Wrap
