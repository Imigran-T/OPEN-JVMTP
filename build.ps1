param([string]$JavaHome = "")

$ErrorActionPreference = "Stop"
$Kit = $PSScriptRoot

$javac = "javac"
$java = "java"
$jar = "jar"
if ($JavaHome -ne "") {
    $javac = Join-Path $JavaHome "bin\javac.exe"
    $java = Join-Path $JavaHome "bin\java.exe"
    $jar = Join-Path $JavaHome "bin\jar.exe"
}

$src = Join-Path $Kit "src"
$lib = Join-Path $Kit "lib"
$build = Join-Path $Kit "build"
$classes = Join-Path $build "classes"
$stage = Join-Path $build "stage"
$out = Join-Path $Kit "jvmtp-pure-java.jar"

Write-Host "== clean =="
if (Test-Path $build) { Remove-Item $build -Recurse -Force }
New-Item -ItemType Directory -Force $classes | Out-Null
New-Item -ItemType Directory -Force $stage | Out-Null

Write-Host "== compile =="
$sources = Get-ChildItem $src -Recurse -File -Filter *.java | ForEach-Object { $_.FullName }
$cp = (Get-ChildItem $lib -File -Filter *.jar | ForEach-Object { $_.FullName }) -join [IO.Path]::PathSeparator
$oldPref = $ErrorActionPreference
$ErrorActionPreference = "Continue"
& $javac -encoding UTF-8 -cp $cp -d $classes $sources 2>&1 | ForEach-Object { Write-Host $_ }
if ($LASTEXITCODE -ne 0) { throw "javac failed" }
$ErrorActionPreference = $oldPref

Write-Host "== stage =="
Copy-Item (Join-Path $classes "*") $stage -Recurse -Force
Copy-Item (Join-Path $Kit "LICENSE") $stage -Force
Copy-Item $src (Join-Path $stage "java-source") -Recurse -Force

Write-Host "== package =="
if (Test-Path $out) { Remove-Item $out -Force }
& $jar --create --file $out --main-class me.jumanji144.jvmtp.PublicMain -C $stage .
if ($LASTEXITCODE -ne 0) { throw "jar failed" }

Write-Host "== verify =="
$result = & $java -jar $out --whoami
if ($LASTEXITCODE -ne 0 -or $result.Trim() -ne "idk vro") { throw "CLI verification failed: $result" }

$hash = (Get-FileHash $out -Algorithm SHA256).Hash.ToLowerInvariant()
Write-Host "OK  $out"
Write-Host "SHA256  $hash"
Write-Host "SIZE  $((Get-Item $out).Length) bytes"
