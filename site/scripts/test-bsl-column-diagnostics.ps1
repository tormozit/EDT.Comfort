param(
    [string]$BundleProfile = 'C:\VC\EDT-plugin-WS\.metadata\.plugins\org.eclipse.pde.core\Eclipse Application\org.eclipse.equinox.simpleconfigurator\bundles.info',
    [string]$Main,
    [string]$JavaHome = 'C:\Program Files\1C\1CE\components\axiom-jdk-full-17.0.16+12-x86_64',
    [string]$TestSource,
    [string[]]$TestArguments = @()
)

$ErrorActionPreference = 'Stop'
$repo = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '../..')).Path
if (!$Main) { $Main = Join-Path $repo 'plugin/bin' }
$mainArtifact = (Resolve-Path -LiteralPath $Main).Path
$profile = (Resolve-Path -LiteralPath $BundleProfile).Path
$java = (Resolve-Path -LiteralPath (Join-Path $JavaHome 'bin/java.exe')).Path
$test = if ($TestSource) { (Resolve-Path -LiteralPath $TestSource).Path }
    else { Join-Path $PSScriptRoot 'tests/BslColumnDiagnosticsTest.java' }
$installation = Split-Path (Split-Path (Split-Path $profile -Parent) -Parent) -Parent
$bundles = foreach ($line in Get-Content -LiteralPath $profile -Encoding UTF8) {
    if ($line -match '^\s*(#|$)') { continue }
    $fields = $line -split ',', 5
    if ($fields.Count -ne 5) { throw "Неверная запись в $profile. $line" }
    $location = $fields[2] -replace '^reference:', ''
    if (!$location.EndsWith('.jar') -or $fields[0].StartsWith('tormozit.comfort')) { continue }
    if ($location.StartsWith('file:')) {
        ([uri]($location -replace '^file:/([A-Za-z]:)', 'file:///$1')).LocalPath
    } else {
        Join-Path $installation $location
    }
}

$output = Join-Path $repo ('.tmp/bsl-column-diagnostics/' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $output -Force | Out-Null
$argsPath = Join-Path $output 'java.args'
$classPath = (@($mainArtifact, (Join-Path $repo 'plugin/bin'), (Join-Path $repo 'plugin.early/bin')) + $bundles) -join [IO.Path]::PathSeparator
# Java 17 читает аргументы @file в системной кодировке Windows.
$encoding = [Text.Encoding]::GetEncoding([Globalization.CultureInfo]::CurrentCulture.TextInfo.ANSICodePage)
function JavaArgument([string]$Path) { '"' + $Path.Replace('\', '/') + '"' }
[IO.File]::WriteAllLines($argsPath, @('-Dfile.encoding=UTF-8', '-classpath', (JavaArgument $classPath),
    (JavaArgument $test), (JavaArgument $output)) + @($TestArguments | ForEach-Object { JavaArgument $_ }), $encoding)

& $java "@$argsPath"
exit $LASTEXITCODE
