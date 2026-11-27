$ErrorActionPreference='Stop'
try {
    Add-Type -TypeDefinition 'using System; using System.Text; using System.Runtime.InteropServices; public static class PiperShortPath { [DllImport("kernel32.dll", CharSet=CharSet.Unicode, SetLastError=true)] public static extern uint GetShortPathName(string path, StringBuilder output, uint size); }'
    $original=[IO.Path]::GetFullPath($env:SOLO_PIPER_SOURCE)
    $buffer=New-Object Text.StringBuilder 32768
    $length=[PiperShortPath]::GetShortPathName($original,$buffer,32768)
    $path=$buffer.ToString();$owned=''
    if($length -eq 0 -or $path.Length -gt 100 -or $path -match '[^\x20-\x7E]'){
        $parent=Join-Path $env:SystemRoot 'Temp'
        if($parent -match '[^\x20-\x7E]'){throw 'O Windows não forneceu um caminho compatível com o Piper.'}
        $owned=Join-Path $parent ('solo-piper-'+[Guid]::NewGuid().ToString('N'))
        [void][IO.Directory]::CreateDirectory($owned)
        $path=Join-Path $owned 'model'
        [void](New-Item -ItemType Junction -Path $path -Value $original)
    }
    [IO.File]::WriteAllText($env:SOLO_PIPER_RESULT,(@{path=$path;owned=$owned}|ConvertTo-Json -Compress))
}catch{[Console]::Error.WriteLine($_.Exception.Message);exit 1}
