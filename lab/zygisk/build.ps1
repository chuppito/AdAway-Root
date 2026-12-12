# Windows, PowerShell 7, Android NDK r28c. No installation or device command.
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$sdk=if($env:ANDROID_HOME){$env:ANDROID_HOME}else{"$HOME\AppData\Local\Android\sdk"}
$bin=Join-Path $sdk 'ndk\28.2.13676358\toolchains\llvm\prebuilt\windows-x86_64\bin'
$build="$PSScriptRoot\build"
New-Item -ItemType Directory -Force $build | Out-Null
if((git hash-object --no-filters include/zygisk.hpp) -ne '9749755fbc61d167fd2e0a2bd84a7cb63e821c7f'){throw 'Unexpected API header'}
$flags=@('-std=c++17','-Wall','-Wextra','-Werror','-O2','-fPIC','-fno-exceptions','-fno-rtti','-fno-threadsafe-statics','-fvisibility=hidden','-nostdlib++','-Wl,-z,relro,-z,now,-z,max-page-size=16384')
$so="$build\arm64-v8a.so"
& "$bin\clang++.exe" --target=aarch64-linux-android29 @flags -shared '-Wl,--no-undefined' '-Wl,-soname,arm64-v8a.so' presence.cpp -llog -o $so
if($LASTEXITCODE){throw 'ARM64 compilation failed'}
& "$bin\llvm-strip.exe" --strip-unneeded $so
if($LASTEXITCODE){throw 'strip failed'}
& "$bin\llvm-readelf.exe" -h -l -d --dyn-syms $so | Set-Content "$build\elf.txt"
if($LASTEXITCODE){throw 'ELF check failed'}
$exports=& "$bin\llvm-nm.exe" --defined-only -D $so
if($LASTEXITCODE -or @($exports).Count -ne 1 -or $exports -notmatch ' T zygisk_module_entry$'){throw "Unexpected exports $exports"}
$imports=& "$bin\llvm-nm.exe" --undefined-only -D $so
if($LASTEXITCODE -or $imports -match 'getaddrinfo|connect$|res_query|socket$|execve|system$|fork$|dlopen|dlsym|mount$'){throw 'Unexpected dependency'}
foreach($abi in 'x86_64','aarch64'){
    & "$bin\clang++.exe" "--target=$abi-linux-android29" @flags test.cpp -o "$build\test-$abi"
    if($LASTEXITCODE){throw 'Unit test compilation failed'}
}
$zip="$build\AdAway-Root-presence-0.1.0-alpha.4-arm64.zip"
$z=[IO.Compression.ZipArchive]::new([IO.File]::Create($zip),[IO.Compression.ZipArchiveMode]::Create)
try {
    foreach($name in 'module.prop','customize.sh','action.sh','skip_mount','disable','zygisk/arm64-v8a.so'){
        $entry=$z.CreateEntry($name)
        $entry.LastWriteTime=[DateTimeOffset]::new(2026,12,12,0,0,0,[TimeSpan]::Zero)
        $stream=$entry.Open()
        try {
            if($name -eq 'zygisk/arm64-v8a.so'){$stream.Write([IO.File]::ReadAllBytes($so))}
            elseif($name -notin 'skip_mount','disable'){
                $bytes=[IO.File]::ReadAllBytes("$PSScriptRoot\package\$name")
                if($bytes -contains 13){throw 'Require LF'}
                $stream.Write($bytes)
            }
        }finally{$stream.Dispose()}
    }
}finally{$z.Dispose()}
(Get-FileHash $zip).Hash+"  "+(Split-Path $zip -Leaf) | Tee-Object "$zip.sha256"
