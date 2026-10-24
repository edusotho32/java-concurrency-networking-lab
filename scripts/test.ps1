[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$repo = Split-Path -Parent $PSScriptRoot
$javac = (Get-Command javac.exe -ErrorAction SilentlyContinue).Source
if (-not $javac) {
    $candidate = 'C:\Program Files\Java\jdk1.8.0_111\bin\javac.exe'
    if (Test-Path -LiteralPath $candidate) { $javac = $candidate }
}
if (-not $javac) { throw 'JDK 8+ not found. Install a JDK or add javac to PATH.' }
$java = Join-Path (Split-Path -Parent $javac) 'java.exe'

$toolDir = Join-Path $repo '.tools'
$buildDir = Join-Path $repo 'build'
$mainOut = Join-Path $buildDir 'classes'
$testOut = Join-Path $buildDir 'test-classes'
New-Item -ItemType Directory -Path $toolDir,$mainOut,$testOut -Force | Out-Null

$junit = Join-Path $toolDir 'junit-platform-console-standalone-1.10.2.jar'
if (-not (Test-Path -LiteralPath $junit)) {
    $uri = 'https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.2/junit-platform-console-standalone-1.10.2.jar'
    Invoke-WebRequest -Uri $uri -OutFile $junit
}

$mainSources = @(Get-ChildItem -LiteralPath (Join-Path $repo 'src\main\java') -Filter '*.java' -Recurse | Select-Object -ExpandProperty FullName)
$testSources = @(Get-ChildItem -LiteralPath (Join-Path $repo 'src\test\java') -Filter '*.java' -Recurse | Select-Object -ExpandProperty FullName)
& $javac -encoding UTF-8 -source 8 -target 8 -d $mainOut $mainSources
if ($LASTEXITCODE -ne 0) { throw 'Main compilation failed.' }
& $javac -encoding UTF-8 -source 8 -target 8 -cp "$mainOut;$junit" -d $testOut $testSources
if ($LASTEXITCODE -ne 0) { throw 'Test compilation failed.' }
& $java -jar $junit execute --class-path "$mainOut;$testOut" --scan-class-path --disable-banner --details=tree
if ($LASTEXITCODE -ne 0) { throw 'JUnit test run failed.' }
