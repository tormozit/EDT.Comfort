param(
    [string]$LogDirectory = (Join-Path $PSScriptRoot '../../.tmp/temp-logs'),
    [string]$Source = '/БСП_3/src/CommonModules/ОбменДаннымиСервер/Module.bsl',
    [string]$Wrapper = 'НастройкиТранспортаУзлаПланаОбмена',
    [string]$Consumer = 'platform:/resource/БСП_3/src/DataProcessors/ПомощникСозданияОбменаДанными/ManagerModule.bsl',
    [int]$MemberOffset = 55707,
    [int]$MemberLength = 'ОбработкаТранспортаСообщенийОбмена'.Length,
    [long]$SaveStamp,
    [string]$IndexType = 'DataProcessorManager',
    [string]$EditorType = 'ОбработкаМенеджер'
)

$ErrorActionPreference = 'Stop'
$saves = @(Get-Content -LiteralPath (Join-Path $LogDirectory 'bsl-save-validation.log') -Encoding UTF8 |
    Where-Object { $_ -match " save file=$([regex]::Escape($Source)) stamp=" })
$save = if ($SaveStamp) { $saves | Where-Object { $_.EndsWith(" stamp=$SaveStamp") } | Select-Object -Last 1 }
    else { $saves | Select-Object -Last 1 }
if (!$save) { throw "Нет сохранения $Source" }
$savedAt = [datetime]($save -split ' ', 2)[0]
$saveIndex = [array]::IndexOf($saves, $save)
$nextSave = if ($saveIndex + 1 -lt $saves.Count) { [datetime]($saves[$saveIndex + 1] -split ' ', 2)[0] }
    else { [datetime]::MaxValue }

$index = Get-Content -LiteralPath (Join-Path $LogDirectory 'bsl-exchange-return-refresh.log') -Encoding UTF8
$publication = $index | Where-Object {
    $_ -match " index module=\S+ method=$([regex]::Escape($Wrapper)) variants=\d+ fieldTypes=.*\b$([regex]::Escape($IndexType))\b" -and
        [datetime]($_ -split ' ', 2)[0] -gt $savedAt -and [datetime]($_ -split ' ', 2)[0] -lt $nextSave
} | Select-Object -First 1
if (!$publication) { throw "Индекс $Wrapper после сохранения не вернул $IndexType" }
$publishedAt = [datetime]($publication -split ' ', 2)[0]
Write-Output "Индекс обёртки $($publishedAt.ToString('HH:mm:ss.fff')) вернул $IndexType"

$hover = Get-Content -LiteralPath (Join-Path $LogDirectory 'bsl-hover-expression-types.log') -Encoding UTF8
$observations = @(
    foreach ($line in $hover) {
        if ($line -notmatch "^([^ ]+) module=$([regex]::Escape($Consumer)) offset=(\d+) types=\[(.*)\]$") { continue }
        $time = [datetime]$Matches[1]
        $offset = [int]$Matches[2]
        if ($time -le $publishedAt -or $time -ge $nextSave -or $offset -lt $MemberOffset -or
            $offset -ge ($MemberOffset + $MemberLength)) { continue }
        [pscustomobject]@{ Time = $time; Types = $Matches[3] }
    }
)
if (!$observations.Count) { throw 'После обновления индекса нет замера типа в соседнем редакторе' }
$last = $observations[-1]
if ($last.Types -cne $EditorType) {
    Write-Output "FAIL $($last.Time.ToString('HH:mm:ss.fff')) редактор показал [$($last.Types)], ожидалось [$EditorType]"
    exit 1
}
Write-Output "PASS $($last.Time.ToString('HH:mm:ss.fff')) редактор показал [$($last.Types)]"
