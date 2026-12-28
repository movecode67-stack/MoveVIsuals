package com.poppo.wifiVisuals.client.lyrics;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.hud.CoverArt;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Base64;
import java.util.Deque;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class MediaWatcher {
   private static final String SCRIPT = "$ErrorActionPreference = 'Stop'\ntrap { [Console]::Error.WriteLine('wifi-media: ' + $_.Exception.Message + ' ' + $_.InvocationInfo.PositionMessage); exit 2 }\n[Console]::OutputEncoding = [System.Text.Encoding]::UTF8\nAdd-Type -AssemblyName System.Runtime.WindowsRuntime\nAdd-Type -AssemblyName System.Drawing\n$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {\n    $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]\nfunction Await($op, [Type]$type) { $t = $asTask.MakeGenericMethod($type).Invoke($null, @($op)); $t.Wait(-1) | Out-Null; $t.Result }\n[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime] | Out-Null\n[Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime] | Out-Null\n$mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])\n$propsType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties]\n$streamType = [Windows.Storage.Streams.IRandomAccessStreamWithContentType]\n$parent = __PID__\n# not [Console]::In: on Windows PowerShell its ReadLineAsync waits for a line, so the helper would hang\n# here until the game sends a command. A plain reader over the input stream really reads in the background.\n$commands = New-Object System.IO.StreamReader -ArgumentList @([Console]::OpenStandardInput(), [System.Text.Encoding]::UTF8)\n$stdin = $commands.ReadLineAsync()\n[Windows.Storage.Streams.DataReader, Windows.Storage.Streams, ContentType = WindowsRuntime] | Out-Null\n$md5 = $null; try { $md5 = [System.Security.Cryptography.SHA1]::Create() } catch { }\nfunction Fingerprint($b) {\n    if ($md5) { return [Convert]::ToBase64String($md5.ComputeHash($b)) }\n    return [string]$b.Length + ':' + [string]$b[[int]($b.Length / 3)] + ':' + [string]$b[[int]($b.Length * 2 / 3)] + ':' + [string]$b[$b.Length - 1]\n}\n$lastKey = ''; $art = ''; $artHash = ''; $artErr = ''; $artUntil = [DateTime]::MinValue; $artNext = [DateTime]::MinValue; $n = 0\n# the cover's bytes. The player's stream comes from another process and PowerShell then sees a bare COM\n# object without any of its methods, so they are called through their interfaces (reflection), which works\n# either way: first as a .NET stream, then with a DataReader in chunks (also when the size is not known).\n# When both fail the reasons go back to the game.\n# (a failure here must not stop the music: the cover then reports why)\n$asStream = $null; $readerNew = $null; $toArray = $null; $seek = $null; $dispose = $null\ntry {\n    [Windows.Storage.Streams.IInputStream, Windows.Storage.Streams, ContentType = WindowsRuntime] | Out-Null\n    [Windows.Storage.Streams.IRandomAccessStream, Windows.Storage.Streams, ContentType = WindowsRuntime] | Out-Null\n    [Windows.Storage.Streams.IBuffer, Windows.Storage.Streams, ContentType = WindowsRuntime] | Out-Null\n    [Windows.Storage.Streams.InputStreamOptions, Windows.Storage.Streams, ContentType = WindowsRuntime] | Out-Null\n    $iInput = [Windows.Storage.Streams.IInputStream]\n    $iRandom = [Windows.Storage.Streams.IRandomAccessStream]\n    $asStream = [System.IO.WindowsRuntimeStreamExtensions].GetMethod('AsStreamForRead', [Type[]]@($iInput))\n    $readerNew = [Windows.Storage.Streams.DataReader].GetConstructor([Type[]]@($iInput))\n    $toArray = [System.Runtime.InteropServices.WindowsRuntime.WindowsRuntimeBufferExtensions].GetMethod('ToArray', [Type[]]@([Windows.Storage.Streams.IBuffer]))\n    $seek = $iRandom.GetMethod('Seek')\n    $dispose = [System.IDisposable].GetMethod('Dispose')\n} catch { }\nfunction Raw($o) { if ($o -is [System.Management.Automation.PSObject]) { return $o.psobject.BaseObject } return $o }\nfunction ReadArt($p) {\n    $ras = Raw (Await ($p.Thumbnail.OpenReadAsync()) $streamType)\n    $why = @()\n    try {\n        try {\n            $st = $asStream.Invoke($null, [object[]]@($ras))\n            $ms = New-Object System.IO.MemoryStream\n            $st.CopyTo($ms)\n            if ($ms.Length -gt 0) { return ,$ms.ToArray() }\n            $why += 'stream: empty'\n        } catch { $why += ('stream: ' + $_.Exception.InnerException.Message + ' ' + $_.Exception.Message) }\n        try {\n            try { $seek.Invoke($ras, [object[]]@([uint64]0)) | Out-Null } catch { }\n            $reader = $readerNew.Invoke([object[]]@($ras))\n            $reader.InputStreamOptions = [Windows.Storage.Streams.InputStreamOptions]::Partial\n            $all = New-Object System.IO.MemoryStream\n            for ($k = 0; $k -lt 400; $k++) {\n                $got = Await ($reader.LoadAsync(65536)) ([uint32])\n                if ($got -eq 0) { break }\n                $buf = Raw ($reader.ReadBuffer($got))\n                $chunk = $toArray.Invoke($null, [object[]]@($buf))\n                $all.Write($chunk, 0, $chunk.Length)\n            }\n            try { $dispose.Invoke($reader, $null) | Out-Null } catch { }\n            if ($all.Length -gt 0) { return ,$all.ToArray() }\n            $why += 'reader: empty'\n        } catch { $why += ('reader: ' + $_.Exception.InnerException.Message + ' ' + $_.Exception.Message) }\n        throw ('could not read the cover stream (' + ($why -join ' | ') + ')')\n    } finally {\n        # closing it must never throw the cover that was just read away\n        try { $dispose.Invoke($ras, $null) | Out-Null } catch { }\n    }\n}\n# the cover made a 128 x 128 PNG cut square from its middle, here with Windows' own decoder (any JPEG, PNG,\n# BMP or GIF the player gives); the game reads PNG itself. Unchanged when that does not work.\nfunction ToPng($bytes) {\n    try {\n        $ms = [System.IO.MemoryStream]::new($bytes)\n        $img = [System.Drawing.Image]::FromStream($ms)\n        try {\n            $side = [Math]::Min($img.Width, $img.Height)\n            $sx = [int](($img.Width - $side) / 2); $sy = [int](($img.Height - $side) / 2)\n            $bmp = New-Object System.Drawing.Bitmap 128, 128\n            $g = [System.Drawing.Graphics]::FromImage($bmp)\n            $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic\n            $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality\n            $g.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality\n            $ia = New-Object System.Drawing.Imaging.ImageAttributes\n            $ia.SetWrapMode([System.Drawing.Drawing2D.WrapMode]::TileFlipXY)\n            $g.DrawImage($img, (New-Object System.Drawing.Rectangle 0, 0, 128, 128), $sx, $sy, $side, $side, [System.Drawing.GraphicsUnit]::Pixel, $ia)\n            $g.Dispose()\n            $out = New-Object System.IO.MemoryStream\n            $bmp.Save($out, [System.Drawing.Imaging.ImageFormat]::Png)\n            $bmp.Dispose()\n            return ,$out.ToArray()\n        } finally { $img.Dispose(); $ms.Dispose() }\n    } catch { return ,$bytes }\n}\nwhile ($true) {\n    if (-not (Get-Process -Id $parent -ErrorAction SilentlyContinue)) { exit }\n    $s = $null\n    foreach ($x in $mgr.GetSessions()) { if ($x.SourceAppUserModelId -match 'Spotify') { $s = $x; break } }\n    if (-not $s) { $s = $mgr.GetCurrentSession() }\n    if ($stdin.IsCompleted) {\n        $cmd = $stdin.Result\n        if ($cmd -eq $null) { exit }\n        if ($s) {\n            try {\n                switch ($cmd.Trim()) {\n                    'toggle' { Await ($s.TryTogglePlayPauseAsync()) ([bool]) | Out-Null }\n                    'next' { Await ($s.TrySkipNextAsync()) ([bool]) | Out-Null }\n                    'prev' { Await ($s.TrySkipPreviousAsync()) ([bool]) | Out-Null }\n                }\n            } catch { }\n        }\n        $stdin = $commands.ReadLineAsync()\n    }\n    if ($s) {\n        try {\n            $p = Await ($s.TryGetMediaPropertiesAsync()) $propsType\n            $tl = $s.GetTimelineProperties(); $pb = $s.GetPlaybackInfo()\n            $key = [string]$p.Title + '|' + [string]$p.Artist\n            if ($key -ne $lastKey) { $lastKey = $key; $art = ''; $artHash = ''; $artUntil = [DateTime]::Now.AddSeconds(12); $artNext = [DateTime]::Now }\n            # the cover often comes (or changes from the last song's) a moment after the title: look every\n            # second for a while, then now and then; a new file only when the picture really changed\n            if ([DateTime]::Now -ge $artNext) {\n                $wait = 5000; if ([DateTime]::Now -lt $artUntil) { $wait = 900 }\n                $artNext = [DateTime]::Now.AddMilliseconds($wait)\n                try {\n                    if ($p.Thumbnail) {\n                        $bytes = ReadArt $p\n                        if (($null -ne $bytes) -and $bytes.Length -gt 0) {\n                            $h = Fingerprint $bytes\n                            if ($h -ne $artHash) {\n                                $global:n++\n                                # a new name every time (also after the helper was restarted), so the game\n                                # never takes a new cover for one it has already shown\n                                $path = Join-Path ([System.IO.Path]::GetTempPath()) ('move-visuals-cover-' + $parent + '-' + [DateTime]::Now.Ticks + '-' + $global:n + '.img')\n                                [System.IO.File]::WriteAllBytes($path, (ToPng $bytes))\n                                $artHash = $h; $art = $path\n                            }\n                            $artErr = ''\n                        } else { $artErr = 'the cover is empty' }\n                    } elseif ([DateTime]::Now -ge $artUntil -and $art -eq '') { $artErr = 'the player gives no cover (no thumbnail)' } else { $artErr = '' }\n                } catch { $artErr = [string]$_.Exception.Message }\n            }\n            $o = [ordered]@{ app = $s.SourceAppUserModelId; title = $p.Title; artist = $p.Artist; album = $p.AlbumTitle\n                status = [string]$pb.PlaybackStatus; pos = [long]$tl.Position.TotalMilliseconds\n                dur = [long]$tl.EndTime.TotalMilliseconds; ago = [long]([DateTimeOffset]::Now - $tl.LastUpdatedTime).TotalMilliseconds\n                art = $art; arterr = $artErr }\n            [Console]::Out.WriteLine(($o | ConvertTo-Json -Compress))\n        } catch { [Console]::Out.WriteLine((@{ error = [string]$_.Exception.Message } | ConvertTo-Json -Compress)) }\n    } else { [Console]::Out.WriteLine('{\"none\":1}') }\n    [Console]::Out.Flush()\n    Start-Sleep -Milliseconds 250\n}\n";
   private static final MediaWatcher SHARED = new MediaWatcher();
   private Process process;
   private OutputStream commands;
   private volatile MediaWatcher.Track track;
   private volatile long lastLine;
   private long nextStart;
   private volatile int failures;
   private volatile long lastWanted;
   private volatile String problem;
   private volatile boolean announced;
   private volatile boolean toldNone;
   private String lastLogged;
   private String lastCoverProblem = "";

   public static MediaWatcher shared() {
      return SHARED;
   }

   public static boolean supported() {
      return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
   }

   public String problem() {
      return this.problem;
   }

   private static String powershell() {
      for (String var : new String[]{"SystemRoot", "windir"}) {
         String root = System.getenv(var);
         if (root != null && !root.isBlank()) {
            for (String dir : new String[]{"System32", "Sysnative"}) {
               Path p = Path.of(root, new String[]{dir, "WindowsPowerShell", "v1.0", "powershell.exe"});
               if (Files.isRegularFile(p, new LinkOption[0])) {
                  return p.toString();
               }
            }
         }
      }

      Path p = Path.of("C:\\Windows", new String[]{"System32", "WindowsPowerShell", "v1.0", "powershell.exe"});
      return Files.isRegularFile(p, new LinkOption[0]) ? p.toString() : "powershell.exe";
   }

   private synchronized void report(String what, Throwable error) {
      this.problem = what;
      if (!what.equals(this.lastLogged)) {
         this.lastLogged = what;
         if (error != null) {
            WifiVisualsClient.LOGGER.warn("Media watcher: {}", what, error);
         } else {
            WifiVisualsClient.LOGGER.warn("Media watcher: {}", what);
         }
      }
   }

   public MediaWatcher.Track current() {
      MediaWatcher.Track t = this.track;
      return t != null && System.currentTimeMillis() - this.lastLine < 5000L ? t : null;
   }

   public MediaWatcher.Track current(boolean onlySpotify) {
      MediaWatcher.Track t = this.current();
      return t != null && (!onlySpotify || t.isSpotify()) ? t : null;
   }

   public synchronized void keepRunning() {
      if (supported()) {
         this.lastWanted = System.currentTimeMillis();
         if (this.process == null || !this.process.isAlive()) {
            long now = System.currentTimeMillis();
            if (now >= this.nextStart) {
               this.nextStart = now + Math.min(60000L, 2000L << Math.min(5, this.failures));
               this.failures++;

               try {
                  String script = "$ErrorActionPreference = 'Stop'\ntrap { [Console]::Error.WriteLine('wifi-media: ' + $_.Exception.Message + ' ' + $_.InvocationInfo.PositionMessage); exit 2 }\n[Console]::OutputEncoding = [System.Text.Encoding]::UTF8\nAdd-Type -AssemblyName System.Runtime.WindowsRuntime\nAdd-Type -AssemblyName System.Drawing\n$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {\n    $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]\nfunction Await($op, [Type]$type) { $t = $asTask.MakeGenericMethod($type).Invoke($null, @($op)); $t.Wait(-1) | Out-Null; $t.Result }\n[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime] | Out-Null\n[Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime] | Out-Null\n$mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])\n$propsType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties]\n$streamType = [Windows.Storage.Streams.IRandomAccessStreamWithContentType]\n$parent = __PID__\n# not [Console]::In: on Windows PowerShell its ReadLineAsync waits for a line, so the helper would hang\n# here until the game sends a command. A plain reader over the input stream really reads in the background.\n$commands = New-Object System.IO.StreamReader -ArgumentList @([Console]::OpenStandardInput(), [System.Text.Encoding]::UTF8)\n$stdin = $commands.ReadLineAsync()\n[Windows.Storage.Streams.DataReader, Windows.Storage.Streams, ContentType = WindowsRuntime] | Out-Null\n$md5 = $null; try { $md5 = [System.Security.Cryptography.SHA1]::Create() } catch { }\nfunction Fingerprint($b) {\n    if ($md5) { return [Convert]::ToBase64String($md5.ComputeHash($b)) }\n    return [string]$b.Length + ':' + [string]$b[[int]($b.Length / 3)] + ':' + [string]$b[[int]($b.Length * 2 / 3)] + ':' + [string]$b[$b.Length - 1]\n}\n$lastKey = ''; $art = ''; $artHash = ''; $artErr = ''; $artUntil = [DateTime]::MinValue; $artNext = [DateTime]::MinValue; $n = 0\n# the cover's bytes. The player's stream comes from another process and PowerShell then sees a bare COM\n# object without any of its methods, so they are called through their interfaces (reflection), which works\n# either way: first as a .NET stream, then with a DataReader in chunks (also when the size is not known).\n# When both fail the reasons go back to the game.\n# (a failure here must not stop the music: the cover then reports why)\n$asStream = $null; $readerNew = $null; $toArray = $null; $seek = $null; $dispose = $null\ntry {\n    [Windows.Storage.Streams.IInputStream, Windows.Storage.Streams, ContentType = WindowsRuntime] | Out-Null\n    [Windows.Storage.Streams.IRandomAccessStream, Windows.Storage.Streams, ContentType = WindowsRuntime] | Out-Null\n    [Windows.Storage.Streams.IBuffer, Windows.Storage.Streams, ContentType = WindowsRuntime] | Out-Null\n    [Windows.Storage.Streams.InputStreamOptions, Windows.Storage.Streams, ContentType = WindowsRuntime] | Out-Null\n    $iInput = [Windows.Storage.Streams.IInputStream]\n    $iRandom = [Windows.Storage.Streams.IRandomAccessStream]\n    $asStream = [System.IO.WindowsRuntimeStreamExtensions].GetMethod('AsStreamForRead', [Type[]]@($iInput))\n    $readerNew = [Windows.Storage.Streams.DataReader].GetConstructor([Type[]]@($iInput))\n    $toArray = [System.Runtime.InteropServices.WindowsRuntime.WindowsRuntimeBufferExtensions].GetMethod('ToArray', [Type[]]@([Windows.Storage.Streams.IBuffer]))\n    $seek = $iRandom.GetMethod('Seek')\n    $dispose = [System.IDisposable].GetMethod('Dispose')\n} catch { }\nfunction Raw($o) { if ($o -is [System.Management.Automation.PSObject]) { return $o.psobject.BaseObject } return $o }\nfunction ReadArt($p) {\n    $ras = Raw (Await ($p.Thumbnail.OpenReadAsync()) $streamType)\n    $why = @()\n    try {\n        try {\n            $st = $asStream.Invoke($null, [object[]]@($ras))\n            $ms = New-Object System.IO.MemoryStream\n            $st.CopyTo($ms)\n            if ($ms.Length -gt 0) { return ,$ms.ToArray() }\n            $why += 'stream: empty'\n        } catch { $why += ('stream: ' + $_.Exception.InnerException.Message + ' ' + $_.Exception.Message) }\n        try {\n            try { $seek.Invoke($ras, [object[]]@([uint64]0)) | Out-Null } catch { }\n            $reader = $readerNew.Invoke([object[]]@($ras))\n            $reader.InputStreamOptions = [Windows.Storage.Streams.InputStreamOptions]::Partial\n            $all = New-Object System.IO.MemoryStream\n            for ($k = 0; $k -lt 400; $k++) {\n                $got = Await ($reader.LoadAsync(65536)) ([uint32])\n                if ($got -eq 0) { break }\n                $buf = Raw ($reader.ReadBuffer($got))\n                $chunk = $toArray.Invoke($null, [object[]]@($buf))\n                $all.Write($chunk, 0, $chunk.Length)\n            }\n            try { $dispose.Invoke($reader, $null) | Out-Null } catch { }\n            if ($all.Length -gt 0) { return ,$all.ToArray() }\n            $why += 'reader: empty'\n        } catch { $why += ('reader: ' + $_.Exception.InnerException.Message + ' ' + $_.Exception.Message) }\n        throw ('could not read the cover stream (' + ($why -join ' | ') + ')')\n    } finally {\n        # closing it must never throw the cover that was just read away\n        try { $dispose.Invoke($ras, $null) | Out-Null } catch { }\n    }\n}\n# the cover made a 128 x 128 PNG cut square from its middle, here with Windows' own decoder (any JPEG, PNG,\n# BMP or GIF the player gives); the game reads PNG itself. Unchanged when that does not work.\nfunction ToPng($bytes) {\n    try {\n        $ms = [System.IO.MemoryStream]::new($bytes)\n        $img = [System.Drawing.Image]::FromStream($ms)\n        try {\n            $side = [Math]::Min($img.Width, $img.Height)\n            $sx = [int](($img.Width - $side) / 2); $sy = [int](($img.Height - $side) / 2)\n            $bmp = New-Object System.Drawing.Bitmap 128, 128\n            $g = [System.Drawing.Graphics]::FromImage($bmp)\n            $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic\n            $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality\n            $g.CompositingQuality = [System.Drawing.Drawing2D.CompositingQuality]::HighQuality\n            $ia = New-Object System.Drawing.Imaging.ImageAttributes\n            $ia.SetWrapMode([System.Drawing.Drawing2D.WrapMode]::TileFlipXY)\n            $g.DrawImage($img, (New-Object System.Drawing.Rectangle 0, 0, 128, 128), $sx, $sy, $side, $side, [System.Drawing.GraphicsUnit]::Pixel, $ia)\n            $g.Dispose()\n            $out = New-Object System.IO.MemoryStream\n            $bmp.Save($out, [System.Drawing.Imaging.ImageFormat]::Png)\n            $bmp.Dispose()\n            return ,$out.ToArray()\n        } finally { $img.Dispose(); $ms.Dispose() }\n    } catch { return ,$bytes }\n}\nwhile ($true) {\n    if (-not (Get-Process -Id $parent -ErrorAction SilentlyContinue)) { exit }\n    $s = $null\n    foreach ($x in $mgr.GetSessions()) { if ($x.SourceAppUserModelId -match 'Spotify') { $s = $x; break } }\n    if (-not $s) { $s = $mgr.GetCurrentSession() }\n    if ($stdin.IsCompleted) {\n        $cmd = $stdin.Result\n        if ($cmd -eq $null) { exit }\n        if ($s) {\n            try {\n                switch ($cmd.Trim()) {\n                    'toggle' { Await ($s.TryTogglePlayPauseAsync()) ([bool]) | Out-Null }\n                    'next' { Await ($s.TrySkipNextAsync()) ([bool]) | Out-Null }\n                    'prev' { Await ($s.TrySkipPreviousAsync()) ([bool]) | Out-Null }\n                }\n            } catch { }\n        }\n        $stdin = $commands.ReadLineAsync()\n    }\n    if ($s) {\n        try {\n            $p = Await ($s.TryGetMediaPropertiesAsync()) $propsType\n            $tl = $s.GetTimelineProperties(); $pb = $s.GetPlaybackInfo()\n            $key = [string]$p.Title + '|' + [string]$p.Artist\n            if ($key -ne $lastKey) { $lastKey = $key; $art = ''; $artHash = ''; $artUntil = [DateTime]::Now.AddSeconds(12); $artNext = [DateTime]::Now }\n            # the cover often comes (or changes from the last song's) a moment after the title: look every\n            # second for a while, then now and then; a new file only when the picture really changed\n            if ([DateTime]::Now -ge $artNext) {\n                $wait = 5000; if ([DateTime]::Now -lt $artUntil) { $wait = 900 }\n                $artNext = [DateTime]::Now.AddMilliseconds($wait)\n                try {\n                    if ($p.Thumbnail) {\n                        $bytes = ReadArt $p\n                        if (($null -ne $bytes) -and $bytes.Length -gt 0) {\n                            $h = Fingerprint $bytes\n                            if ($h -ne $artHash) {\n                                $global:n++\n                                # a new name every time (also after the helper was restarted), so the game\n                                # never takes a new cover for one it has already shown\n                                $path = Join-Path ([System.IO.Path]::GetTempPath()) ('move-visuals-cover-' + $parent + '-' + [DateTime]::Now.Ticks + '-' + $global:n + '.img')\n                                [System.IO.File]::WriteAllBytes($path, (ToPng $bytes))\n                                $artHash = $h; $art = $path\n                            }\n                            $artErr = ''\n                        } else { $artErr = 'the cover is empty' }\n                    } elseif ([DateTime]::Now -ge $artUntil -and $art -eq '') { $artErr = 'the player gives no cover (no thumbnail)' } else { $artErr = '' }\n                } catch { $artErr = [string]$_.Exception.Message }\n            }\n            $o = [ordered]@{ app = $s.SourceAppUserModelId; title = $p.Title; artist = $p.Artist; album = $p.AlbumTitle\n                status = [string]$pb.PlaybackStatus; pos = [long]$tl.Position.TotalMilliseconds\n                dur = [long]$tl.EndTime.TotalMilliseconds; ago = [long]([DateTimeOffset]::Now - $tl.LastUpdatedTime).TotalMilliseconds\n                art = $art; arterr = $artErr }\n            [Console]::Out.WriteLine(($o | ConvertTo-Json -Compress))\n        } catch { [Console]::Out.WriteLine((@{ error = [string]$_.Exception.Message } | ConvertTo-Json -Compress)) }\n    } else { [Console]::Out.WriteLine('{\"none\":1}') }\n    [Console]::Out.Flush()\n    Start-Sleep -Milliseconds 250\n}\n"
                     .replace("__PID__", String.valueOf(ProcessHandle.current().pid()));
                  String encoded = Base64.getEncoder().encodeToString(script.getBytes(StandardCharsets.UTF_16LE));
                  String exe = powershell();
                  this.process = new ProcessBuilder(
                        new String[]{exe, "-NoProfile", "-NonInteractive", "-WindowStyle", "Hidden", "-ExecutionPolicy", "Bypass", "-EncodedCommand", encoded}
                     )
                     .start();
                  this.commands = this.process.getOutputStream();
                  Process p = this.process;
                  Deque<String> errors = new ArrayDeque();
                  Thread err = new Thread(() -> readErrors(p, errors), "wifi-media-watcher-err");
                  err.setDaemon(true);
                  err.start();
                  Thread reader = new Thread(() -> this.read(p, errors, exe), "wifi-media-watcher");
                  reader.setDaemon(true);
                  reader.start();
                  Thread idle = new Thread(() -> this.stopWhenUnused(p), "wifi-media-watcher-idle");
                  idle.setDaemon(true);
                  idle.start();
               } catch (Exception e) {
                  this.report("could not start Windows PowerShell (" + e.getMessage() + ")", e);
                  this.process = null;
                  this.commands = null;
               }
            }
         }
      }
   }

   public void keepRunning(boolean onlySpotify) {
      this.keepRunning();
   }

   public void togglePlay() {
      this.send("toggle");
   }

   public void next() {
      this.send("next");
   }

   public void previous() {
      this.send("prev");
   }

   private synchronized void send(String command) {
      if (this.commands != null && this.process != null && this.process.isAlive()) {
         try {
            this.commands.write((command + "\n").getBytes(StandardCharsets.UTF_8));
            this.commands.flush();
         } catch (Exception e) {
            WifiVisualsClient.LOGGER.debug("Media command {} failed", command, e);
         }

         MediaWatcher.Track t = this.track;
         if (t != null && command.equals("toggle")) {
            this.track = new MediaWatcher.Track(
               t.app(), t.title(), t.artist(), t.album(), !t.playing(), t.positionNow(), t.durMs(), System.currentTimeMillis(), t.art()
            );
         }
      }
   }

   private void stopWhenUnused(Process p) {
      long started = System.currentTimeMillis();

      while (p.isAlive()) {
         try {
            Thread.sleep(2000L);
         } catch (InterruptedException e) {
            return;
         }

         long now = System.currentTimeMillis();
         if (this.lastLine < started && now - started > 15000L) {
            this.report("the PowerShell helper is running but has not answered for 15 s", null);
         }

         if (now - this.lastWanted > 6000L) {
            synchronized (this) {
               if (this.process == p) {
                  this.stop();
               }

               return;
            }
         }
      }
   }

   private void read(Process p, Deque<String> errors, String exe) {
      boolean any = false;

      try {
         BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8));

         String line;
         try {
            while ((line = in.readLine()) != null) {
               long now = System.currentTimeMillis();
               this.lastLine = now;
               this.failures = 0;
               if (!any) {
                  any = true;
                  this.problem = null;
                  this.lastLogged = null;
               }

               MediaWatcher.Track t = parse(line, now);
               this.track = t;
               this.coverProblem(line);
               if (t == null) {
                  this.note(line);
               } else {
                  this.problem = null;
               }

               if (t != null && !this.announced) {
                  this.announced = true;
                  WifiVisualsClient.LOGGER.info("Media watcher: reading {} ({})", t.app(), exe);
               }
            }
         } catch (Throwable var17) {
            try {
               in.close();
            } catch (Throwable var15) {
               var17.addSuppressed(var15);
            }

            throw var17;
         }

         in.close();
      } catch (Exception var18) {
      }

      synchronized (this) {
         if (this.process != p) {
            return;
         }
      }

      int code;
      try {
         code = p.waitFor();
      } catch (InterruptedException e) {
         return;
      }

      try {
         Thread.sleep(200L);
      } catch (InterruptedException var13) {
      }

      String why;
      synchronized (errors) {
         why = errors.isEmpty() ? "" : String.join(" | ", errors);
      }

      this.report("the PowerShell helper stopped (exit code " + code + (any ? "" : ", it never answered") + ")" + (why.isEmpty() ? "" : ": " + why), null);
   }

   private static void readErrors(Process p, Deque<String> errors) {
      try {
         BufferedReader in = new BufferedReader(new InputStreamReader(p.getErrorStream(), StandardCharsets.UTF_8));

         String line;
         try {
            while ((line = in.readLine()) != null) {
               line = line.strip();
               if (!line.isEmpty()) {
                  synchronized (errors) {
                     errors.addLast(line.length() > 300 ? line.substring(0, 300) : line);

                     while (errors.size() > 6) {
                        errors.removeFirst();
                     }
                  }
               }
            }
         } catch (Throwable var8) {
            try {
               in.close();
            } catch (Throwable var6) {
               var8.addSuppressed(var6);
            }

            throw var8;
         }

         in.close();
      } catch (Exception var9) {
      }
   }

   private void note(String line) {
      try {
         JsonObject o = JsonParser.parseString(line.replace("\ufeff", "").trim()).getAsJsonObject();
         if (o.has("error")) {
            this.report("Windows could not read the player: " + str(o, "error"), null);
         } else if (o.has("none") && !this.toldNone) {
            this.toldNone = true;
            WifiVisualsClient.LOGGER.info("Media watcher: running, but Windows shows no player right now (start music in Spotify or a browser)");
         }
      } catch (RuntimeException var3) {
      }
   }

   private static MediaWatcher.Track parse(String line, long now) {
      try {
         JsonObject o = JsonParser.parseString(line.replace("\ufeff", "").trim()).getAsJsonObject();
         if (!o.has("title")) {
            return null;
         }

         String title = str(o, "title");
         if (title.isBlank()) {
            return null;
         }

         long ago = o.has("ago") ? o.get("ago").getAsLong() : 0L;
         return new MediaWatcher.Track(
            str(o, "app"),
            title,
            str(o, "artist"),
            str(o, "album"),
            "Playing".equalsIgnoreCase(str(o, "status")),
            o.has("pos") ? o.get("pos").getAsLong() : 0L,
            o.has("dur") ? o.get("dur").getAsLong() : 0L,
            now - Math.max(0L, ago),
            str(o, "art")
         );
      } catch (RuntimeException e) {
         return null;
      }
   }

   private void coverProblem(String line) {
      if (line.contains("\"arterr\":\"") && !line.contains("\"arterr\":\"\"")) {
         try {
            String why = str(JsonParser.parseString(line.replace("\ufeff", "").trim()).getAsJsonObject(), "arterr");
            if (!why.isBlank() && !why.equals(this.lastCoverProblem)) {
               this.lastCoverProblem = why;
               CoverArt.report("Windows nie dał okładki od odtwarzacza: " + why);
            }
         } catch (RuntimeException var3) {
         }
      }
   }

   private static String str(JsonObject o, String k) {
      return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
   }

   public synchronized void stop() {
      if (this.process != null) {
         this.process.destroy();
         this.process = null;
      }

      this.commands = null;
      this.track = null;
      this.failures = 0;
      this.nextStart = 0L;
   }

   @Environment(EnvType.CLIENT)
   public record Track(String app, String title, String artist, String album, boolean playing, long posMs, long durMs, long stampMs, String art) {
      public String key() {
         return this.artist + "\u0000" + this.title;
      }

      public boolean isSpotify() {
         return this.app.toLowerCase(Locale.ROOT).contains("spotify");
      }

      public long positionNow() {
         long p = this.posMs + (this.playing ? System.currentTimeMillis() - this.stampMs : 0L);
         return this.durMs > 0L ? Math.min(p, this.durMs) : p;
      }
   }
}
