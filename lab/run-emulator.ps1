$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$logs=Join-Path $PSScriptRoot "build/reports/witness"
New-Item -ItemType Directory -Force $logs | Out-Null
Set-Location $logs
$sdk="$HOME\AppData\Local\Android\sdk"
$adb="$sdk\platform-tools\adb.exe"
$target='emulator-5586'
function Invoke-Emu {& $adb -s $target @args}
if((& $adb devices) -match $target){throw 'Port occupé'}
$em=Start-Process "$sdk\emulator\emulator.exe" -WindowStyle Hidden -ArgumentList '-avd Medium_Phone_API_37.0 -port 5586 -read-only -no-window -no-snapshot -no-boot-anim -no-audio -gpu software' -RedirectStandardOutput "$pwd\emu-out.log" -RedirectStandardError "$pwd\emu-err.log" -PassThru
$started=$false
try {
 for($i=0;$i -lt 100;$i++){
  if($em.HasExited){throw "Émulateur arrêté $($em.ExitCode)"}
  if((Invoke-Emu shell getprop sys.boot_completed 2>$null) -eq '1'){$started=$true;break}
  Start-Sleep 3
 }
 if(!$started){throw 'Démarrage incomplet'}
 $files=Get-ChildItem "$PSScriptRoot/build/outputs/apk" -Recurse -Filter *.apk
 if($files.Count -ne 3){throw "APK manquant"}
 foreach($f in $files|Sort-Object Length -Descending){Invoke-Emu install $f.FullName; if($LASTEXITCODE){throw 'installation'}}
 $hashes=Get-FileHash $files.FullName
 $nonce='Dell-'+[guid]::NewGuid().ToString('N')
 $server=Start-Job -ArgumentList $nonce -ScriptBlock {
    param($nonce)
    $listener=[Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback,38765)
    $listener.Start()
    try {
      while($true){
        $socket=$listener.AcceptTcpClient()
        try {
          $stream=$socket.GetStream()
          $stream.ReadTimeout=2000
          $r=[IO.StreamReader]::new($stream)
          $request=$r.ReadLine()
          if($request -ne 'GET http://localhost:38764/alpha3 HTTP/1.1'){continue}
          while($r.ReadLine()){}
          $body="HTTP/1.1 200 OK\r\nContent-Length: $($nonce.Length)\r\nConnection: close\r\n\r\n$nonce".Replace('\r',[string][char]13).Replace('\n',[string][char]10)
          $stream.Write([Text.Encoding]::ASCII.GetBytes($body))
          $request
        }finally{$socket.Dispose()}
      }
    }finally{$listener.Stop()}
 }
 try{
    Invoke-Emu shell pm list instrumentation
    foreach($phase in 'before','during','after'){
        Invoke-Emu shell am force-stop fr.chuppito.lab.first
        Invoke-Emu shell am force-stop fr.chuppito.lab.second
        Invoke-Emu logcat -c
        Invoke-Emu shell am start -W -n fr.chuppito.lab.second/fr.chuppito.lab.Client
        if($phase -eq 'during'){
           Invoke-Emu shell am instrument -w fr.chuppito.lab.first.test/fr.chuppito.lab.RoutingTest
        }else{
           Invoke-Emu shell am start -W -n fr.chuppito.lab.first/fr.chuppito.lab.Client
           Start-Sleep 5
        }
        Invoke-Emu logcat -d -s LabDNS:I | Set-Content "lab3-$phase.txt"
        Invoke-Emu logcat -d -b crash > "lab3-$phase-crash.txt"
    }
    Receive-Job $server
    "Attendu $nonce"
    if(Compare-Object $hashes (Get-FileHash $files.FullName) -Property Path,Hash){throw 'APK changé'}
    $during=Get-Content lab3-during.txt
    $hits=@($during | Where-Object {$_ -match "lab\.first UID=.+HTTP=200 body=$nonce"})
    if(!$hits.Count){throw 'Aucune réponse témoin authentifiée par la valeur de test'}
    if((Get-Content lab3-before.txt,lab3-after.txt) -match 'HTTP=200'){throw 'Réponse hors essai'}
    if($during -match 'lab\.(second|first:worker).*HTTP=200'){throw 'Sélectivité non confirmée'}
    if(!($during -match 'lab\.second UID=.+A=127\.0\.0\.1.+failure=')){throw 'Témoin non mesuré'}
    "Connexions HTTP vérifiées : $($hits.Count). Ceci ne valide aucune exclusion DNS."
 }finally{Stop-Job $server; Remove-Job $server}
}finally{if(!$em.HasExited){Invoke-Emu emu kill}}
