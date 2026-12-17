param([Parameter(Mandatory=$true)][string]$Name,[Parameter(Mandatory=$true)][string]$IconPath)
$ErrorActionPreference='Stop'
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
foreach($folder in @([Environment]::GetFolderPath('DesktopDirectory'),[Environment]::GetFolderPath('Programs'))){
 if(!(Test-Path -LiteralPath $folder -PathType Container)){throw "Shortcut folder missing: $folder"}
 $dest=Join-Path $folder ($Name+'.lnk')
 if(Test-Path -LiteralPath $dest){$old=$shell.CreateShortcut($dest);if($old.TargetPath -ne $exe){throw "Shortcut name occupied: $dest"}}
 $link=$shell.CreateShortcut($dest);$link.TargetPath=$exe;$link.WorkingDirectory=$dir;$link.IconLocation=$icon+',0';$link.Description=$Name;$link.Save()
 $verified=$shell.CreateShortcut($dest);if($verified.TargetPath -ne $exe -or $verified.IconLocation -ne ($icon+',0')){throw "Shortcut verification failed: $dest"}
 foreach($old in Get-ChildItem -LiteralPath $folder -Filter '*.lnk' -File){if($old.FullName -eq $dest){continue};$l=$shell.CreateShortcut($old.FullName);if($l.TargetPath -eq $exe){Move-Item -LiteralPath $old.FullName -Destination (Join-Path $backup ([Guid]::NewGuid().ToString()+'.lnk'))}}
 Write-Output "PASS shortcut: $dest"
}
[IO.File]::WriteAllText((Join-Path $dir 'brand-name.txt'),$Name,[Text.Encoding]::UTF8)
[IO.File]::WriteAllText((Join-Path $dir 'brand-icon-path.txt'),$icon,[Text.Encoding]::UTF8)
