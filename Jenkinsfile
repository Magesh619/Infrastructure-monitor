pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        skipDefaultCheckout(true)
    }

    environment {
        MAVEN = 'C:\\tools\\apache-maven\\apache-maven-3.10.2\\bin\\mvn.cmd'
        DEPLOY = 'C:\\DevOps\\deploy-health-monitor'
        APP_PORT = '8082'
        APP_JAR = 'infrastructure-health-monitor-1.0.0.jar'
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
                echo 'Source code downloaded from GitHub'
            }
        }

        stage('Build and Test') {
            steps {
                echo 'Building application and running unit tests'
                bat '"%MAVEN%" -B clean verify'
            }
        }

        stage('Deploy') {
            steps {
                powershell '''
                    $ErrorActionPreference = "Stop"

                    $deploy = $env:DEPLOY
                    $jar = Join-Path $deploy $env:APP_JAR
                    $pidFile = Join-Path $deploy "app.pid"

                    New-Item -ItemType Directory -Force $deploy | Out-Null

                    # Stop only an older copy of this specific application
                    $oldApps = Get-CimInstance Win32_Process | Where-Object {
                        ($_.Name -eq "java.exe" -or $_.Name -eq "javaw.exe") -and
                        $_.CommandLine -and
                        $_.CommandLine.IndexOf(
                            $jar,
                            [System.StringComparison]::OrdinalIgnoreCase
                        ) -ge 0
                    }

                    foreach ($oldApp in $oldApps) {
                        Write-Host "Stopping previous monitor process: $($oldApp.ProcessId)"
                        Stop-Process -Id $oldApp.ProcessId -Force
                    }

                    Start-Sleep -Seconds 2

                    # Do not terminate any unrelated process using port 8082
                    $listeners = Get-NetTCPConnection -LocalPort ([int]$env:APP_PORT) `
                        -State Listen -ErrorAction SilentlyContinue

                    if ($listeners) {
                        $busyPids = $listeners.OwningProcess -join ", "
                        throw "Port 8082 is already occupied by PID: $busyPids"
                    }

                    # Copy the JAR created by Maven
                    $source = Join-Path $env:WORKSPACE "target\$($env:APP_JAR)"
                    if (!(Test-Path $source)) {
                        throw "Build artifact not found: $source"
                    }
                    Copy-Item $source $jar -Force

                    # Launch Java as an independent Windows process
                    $java = (Get-Command java.exe -ErrorAction Stop).Source
                    $javaw = Join-Path (Split-Path $java) "javaw.exe"
                    if (!(Test-Path $javaw)) {
                        throw "javaw.exe not found: $javaw"
                    }

                    $command = "`"$javaw`" -Dserver.port=$env:APP_PORT -jar `"$jar`""
                    $result = Invoke-CimMethod -ClassName Win32_Process `
                        -MethodName Create -Arguments @{
                            CommandLine = $command
                            CurrentDirectory = $deploy
                        }

                    if ($result.ReturnValue -ne 0) {
                        throw "Could not start application. Windows return code: $($result.ReturnValue)"
                    }

                    Set-Content $pidFile $result.ProcessId
                    Write-Host "Application process started. PID: $($result.ProcessId)"

                    # Wait up to 20 seconds for the health endpoint
                    $healthy = $false
                    for ($i = 1; $i -le 20; $i++) {
                        Start-Sleep -Seconds 1

                        $running = Get-CimInstance Win32_Process `
                            -Filter "ProcessId = $($result.ProcessId)" `
                            -ErrorAction SilentlyContinue

                        if (!$running) {
                            throw "Application process exited before becoming healthy"
                        }

                        try {
                            $response = Invoke-WebRequest `
                                -Uri "http://localhost:$env:APP_PORT/health" `
                                -UseBasicParsing -TimeoutSec 2

                            if ($response.StatusCode -eq 200) {
                                $healthy = $true
                                Write-Host "Health endpoint response: $($response.Content)"
                                break
                            }
                        }
                        catch {
                            Write-Host "Waiting for health endpoint (attempt $i of 20)"
                        }
                    }

                    if (!$healthy) {
                        throw "Health check failed at http://localhost:$env:APP_PORT/health"
                    }

                    $status = Invoke-WebRequest `
                        -Uri "http://localhost:$env:APP_PORT/api/status" `
                        -UseBasicParsing -TimeoutSec 5

                    Write-Host "Status endpoint response: $($status.Content)"
                    Write-Host "Infrastructure Health Monitor deployed successfully!"
                '''
            }
        }
    }

    post {
        success {
            echo 'BUILD, TEST AND DEPLOYMENT SUCCESSFUL!'
        }
        failure {
            echo 'PIPELINE FAILED - CHECK THE CONSOLE OUTPUT'
        }
        always {
            echo 'Pipeline execution completed.'
        }
    }
}
