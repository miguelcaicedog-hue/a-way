function Test-AwayInternet {
    param(
        [int]$TimeoutMs = 4000
    )

    if ($env:AWAY_SIMULAR_SIN_INTERNET -eq '1') {
        return $false
    }

    $client = New-Object System.Net.Sockets.TcpClient
    try {
        $async = $client.BeginConnect('1.1.1.1', 443, $null, $null)
        if (-not $async.AsyncWaitHandle.WaitOne($TimeoutMs, $false)) {
            return $false
        }
        $client.EndConnect($async)
        return [bool]$client.Connected
    } catch {
        return $false
    } finally {
        $client.Close()
    }
}
