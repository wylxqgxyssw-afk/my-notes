param([string]$Name,[Parameter(Mandatory=$true)][string]$IconPath)
$ErrorActionPreference='Stop'
[Console]::OutputEncoding = [Text.Encoding]::UTF8
$site=Join-Path (Split-Path $PSScriptRoot -Parent) 'release-site'
$meta=ConvertFrom-Json ([IO.File]::ReadAllText((Join-Path $site 'version.json'),[Text.Encoding]::UTF8))
$manifest=ConvertFrom-Json ([IO.File]::ReadAllText((Join-Path $site 'manifest.webmanifest'),[Text.Encoding]::UTF8))
if($meta.projectRef -ne 'xzrlqxrfkccswybiowhc' -or $meta.name -cne $manifest.name){throw 'Release identity or name mismatch'}
$Name=[string]$meta.name
if($Name.IndexOfAny([IO.Path]::GetInvalidFileNameChars()) -ge 0 -or $Name.Length -gt 64 -or $Name.Trim() -ne $Name -or !$Name){throw 'Invalid app name'}
$dir=$PSScriptRoot
$exe=Join-Path $dir 'YouDianKongRecord2.exe'
if(!(Test-Path -LiteralPath $exe -PathType Leaf)){throw 'Record2 executable missing'}
Add-Type -AssemblyName System.Drawing
$src=[Drawing.Image]::FromFile($IconPath)
try {
 $bmp=New-Object Drawing.Bitmap(256,256)
 $g=[Drawing.Graphics]::FromImage($bmp)
 try {
  $g.InterpolationMode=[Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
  $g.DrawImage($src,0,0,256,256)
  $mem=New-Object IO.MemoryStream
  $bmp.Save($mem,[Drawing.Imaging.ImageFormat]::Png)
  $png=$mem.ToArray();$mem.Dispose()
 } finally {$g.Dispose();$bmp.Dispose()}
} finally {$src.Dispose()}
$buf=New-Object IO.MemoryStream
$bw=New-Object IO.BinaryWriter($buf)
$bw.Write([UInt16]0);$bw.Write([UInt16]1);$bw.Write([UInt16]1)
$bw.Write([byte]0);$bw.Write([byte]0);$bw.Write([byte]0);$bw.Write([byte]0)
$bw.Write([UInt16]1);$bw.Write([UInt16]32);$bw.Write([UInt32]$png.Length);$bw.Write([UInt32]22);$bw.Write($png)
$ico=$buf.ToArray();$bw.Dispose()
$sha=[Security.Cryptography.SHA256]::Create();$hash=([BitConverter]::ToString($sha.ComputeHash($ico))).Replace('-','').ToLowerInvariant();$sha.Dispose()
$icon=Join-Path $dir ('brand-'+$hash.Substring(0,16)+'.ico')
[IO.File]::WriteAllBytes($icon,$ico)
$shell=New-Object -ComObject WScript.Shell
$backup=Join-Path (Split-Path $dir -Parent) 'shortcut-backups'
[IO.Directory]::CreateDirectory($backup)|Out-Null
$folder=[Environment]::GetFolderPath('DesktopDirectory')
if(!$folder -or !(Test-Path -LiteralPath $folder -PathType Container)){throw 'Actual desktop folder unavailable'}
$success=$false
$previousPathFile=Join-Path $dir 'brand-shortcut-path.txt'
$previous=$null;if(Test-Path -LiteralPath $previousPathFile){$previous=[IO.File]::ReadAllText($previousPathFile,[Text.Encoding]::UTF8).Trim()}
foreach($candidate in @($Name,($Name+' (Record2)'),'Record2',('Record2-'+[Guid]::NewGuid().ToString('N').Substring(0,8)))){
 $dest=Join-Path $folder ($candidate+'.lnk')
 $temp=Join-Path $dir ('Record2-temp-'+[Guid]::NewGuid().ToString('N')+'.lnk')
 try {
  if(Test-Path -LiteralPath $dest){if($shell.CreateShortcut($dest).TargetPath -ne $exe){continue}}
  $link=$shell.CreateShortcut($temp);$link.TargetPath=$exe;$link.WorkingDirectory=$dir;$link.IconLocation=$icon+',0';$link.Description=$Name;$link.Save()
  if(!(Test-Path -LiteralPath $temp -PathType Leaf)){throw 'COM save failed'}
  if(Test-Path -LiteralPath $dest){[IO.File]::Copy($dest,(Join-Path $backup ([Guid]::NewGuid().ToString()+'.lnk')))}
  [IO.File]::Copy($temp,$dest,$true)
  if(!(Test-Path -LiteralPath $dest -PathType Leaf)){throw 'Desktop file missing'}
  if($shell.CreateShortcut($dest).TargetPath -ne $exe){throw 'Desktop target mismatch'}
  $success=$true;[IO.File]::WriteAllText($previousPathFile,$dest,[Text.Encoding]::UTF8);if($previous -and $previous -ne $dest -and [IO.Path]::GetDirectoryName($previous) -eq $folder -and (Test-Path -LiteralPath $previous)){try{if($shell.CreateShortcut($previous).TargetPath -eq $exe){Move-Item -LiteralPath $previous -Destination (Join-Path $backup ([Guid]::NewGuid().ToString()+'.lnk'))}}catch{Write-Warning $_.Exception.Message}};Write-Output ('DESKTOP VERIFIED: '+$dest);break
 } catch {Write-Warning $_.Exception.Message} finally {if(Test-Path -LiteralPath $temp){Remove-Item -LiteralPath $temp -ErrorAction SilentlyContinue}}
}
if(!$success){throw ('Desktop shortcut failed: '+$folder)}
[IO.File]::WriteAllText((Join-Path $dir 'brand-name.txt'),$Name,[Text.Encoding]::UTF8)
[IO.File]::WriteAllText((Join-Path $dir 'brand-icon-path.txt'),$icon,[Text.Encoding]::UTF8)
