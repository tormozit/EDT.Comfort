param(
    [Parameter(Mandatory = $true)]
    [int[]]$WordKeyLine,

    [Parameter(Mandatory = $true)]
    [int[]]$MemberKeyLine,

    [string]$LogPath = (Join-Path $PSScriptRoot '../../.tmp/temp-logs/assist-latency.log')
)

$ErrorActionPreference = 'Stop'
$lines = @(Get-Content -LiteralPath $LogPath -Encoding UTF8)
$cases = @(
    foreach ($line in $WordKeyLine) { @{ Kind = 'word'; Line = $line } }
    foreach ($line in $MemberKeyLine) { @{ Kind = 'member'; Line = $line } }
) | Sort-Object -Property { $_.Line }

$failed = $false
for ($caseIndex = 0; $caseIndex -lt $cases.Count; $caseIndex++) {
    $case = $cases[$caseIndex]
    $keyLine = $case.Line
    if ($keyLine -le 0 -or $keyLine -gt $lines.Count -or
        $lines[$keyLine - 1] -notmatch ' key doc=(?<doc>-?\d+) atNs=(?<time>\d+) .* pending=true accepted=true$') {
        throw "Line ${keyLine}: expected the accepted key that starts the test."
    }

    $document = $Matches.doc
    $keyTime = [long]$Matches.time
    $limit = if ($caseIndex + 1 -lt $cases.Count) { $cases[$caseIndex + 1].Line - 1 } else { $lines.Count }
    $found = $false
    for ($index = $keyLine; $index -lt $limit -and $index -lt $lines.Count; $index++) {
        if ($lines[$index] -notmatch " showPaintDone doc=$document atNs=(?<time>\d+) .* kinds=(?<kinds>\S+) previouslyVisible=false visible=true paintSkipped=false(?: |$)") {
            continue
        }
        $found = $true
        $elapsedNs = [long]$Matches.time - $keyTime
        $kinds = $Matches.kinds -split ','
        $pass = $kinds -contains $case.Kind -and $elapsedNs -ge 0 -and $elapsedNs -lt 300000000
        $result = if ($pass) { 'PASS' } else { 'FAIL' }
        Write-Output ('{0} {1} {2:F1} ms (key line {3}, paint line {4}, shown: {5})' -f
            $result, $case.Kind, ($elapsedNs / 1000000.0), $keyLine, ($index + 1), ($kinds -join ','))
        if (!$pass) { $failed = $true }
        break
    }
    if (!$found) {
        Write-Output "FAIL $($case.Kind): no new visible popup after key line $keyLine"
        $failed = $true
    }
}

if ($failed) { exit 1 }
