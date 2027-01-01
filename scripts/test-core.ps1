$ErrorActionPreference = 'Stop'
Push-Location (Join-Path $PSScriptRoot '..')
$out = Join-Path ([IO.Path]::GetTempPath()) ([guid]::NewGuid().ToString())
try {
  New-Item -ItemType Directory -Path $out | Out-Null
  $files = @(Get-ChildItem src/main/java/com/thirteenalter/eternalfriends/core/*.java) + @(Get-ChildItem tests/com/thirteenalter/eternalfriends/core/*.java)
  & javac --release 21 -Xlint:all -Werror -d $out @($files.FullName)
  if ($LASTEXITCODE -ne 0) { throw 'javac failed' }
  & java -cp $out com.thirteenalter.eternalfriends.core.CoreTest
  if ($LASTEXITCODE -ne 0) { throw 'core tests failed' }
} finally { Remove-Item -Recurse -Force $out; Pop-Location }
