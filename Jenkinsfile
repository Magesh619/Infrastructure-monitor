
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
                echo 'Building application and running JUnit tests'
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

                    # Stop previous copy of this application
                    $oldApps = Get-CimInstance Win32_Process |
                        Where-Object {
                            ($_.Name -eq "java.exe" -or $_.Name -eq "javaw.exe") -and
                            $_.CommandLine -and
                            $_.CommandLine.IndexOf(
                                $jar,
                                [System.StringComparison]::OrdinalIgnoreCase
                            ) -ge 0
                        }

                    foreach ($app in $oldApps) {
                        Write-Host "Stopping old application PID: $($app.ProcessId)"
                        Stop-Process -Id $app.ProcessId -Force
                    }

                    Start-Sleep -Seconds 2

                    # Check port availability
                    $listeners = Get-NetTCPConnection `
                        -LocalPort ([int]$env:APP_PORT) `
                        -State Listen `
                        -ErrorAction SilentlyContinue

                    if ($listeners) {
                        $busyPids = $listeners.OwningProcess -join ", "
                        throw "Port 8082 is occupied by PID: $busyPids"
                    }

                    # Locate the Maven build artifact safely
                    $targetFolder = Join-Path $env:WORKSPACE "target"
                    $source = Join-Path $targetFolder $env:APP_JAR

                    Write-Host "Checking build artifact: $source"

                    if (!(Test-Path -LiteralPath $source)) {
                        throw "Build artifact not found: $source"
                    }

                    # Copy new JAR to deployment folder
                    Copy-Item -LiteralPath $source -Destination $jar -Force

                    Write-Host "JAR copied successfully"

                    # Find Java executables
                    $java = (Get-Command java.exe -ErrorAction Stop).Source
                    $javaw = Join-Path (Split-Path $java) "javaw.exe"

                    if (!(Test-Path $javaw)) {
                        throw "javaw.exe not found: $javaw"
                    }

                    # Start Java as a separate Windows process
                    $command = "`"$javaw`" -Dserver.port=$env:APP_PORT -jar `"$jar`""

                    $result = Invoke-CimMethod `
                        -ClassName Win32_Process `
                        -MethodName Create `
                        -Arguments @{
                            CommandLine = $command
                            CurrentDirectory = $deploy
                        }

                    if ($result.ReturnValue -ne 0) {
                        throw "Java startup failed. Windows return code: $($result.ReturnValue)"
                    }

                    Set-Content $pidFile $result.ProcessId

                    Write-Host "Application started. PID: $($result.ProcessId)"

                    # Verify health endpoint
                    $healthy = $false

                    for ($i = 1; $i -le 20; $i++) {

                        Start-Sleep -Seconds 1

                        $running = Get-CimInstance Win32_Process `
                            -Filter "ProcessId = $($result.ProcessId)" `
                            -ErrorAction SilentlyContinue

                        if (!$running) {
                            throw "Java application stopped unexpectedly"
                        }

                        try {
                            $response = Invoke-WebRequest `
                                -Uri "http://localhost:$env:APP_PORT/health" `
                                -UseBasicParsing `
                                -TimeoutSec 2

                            if ($response.StatusCode -eq 200) {
                                $healthy = $true
                                Write-Host "Health endpoint: $($response.Content)"
                                break
                            }
                        }
                        catch {
                            Write-Host "Waiting for health check: $i of 20"
                        }
                    }

                    if (!$healthy) {
                        throw "Health check failed on port 8082"
                    }

                    # Verify application status
                    $status = Invoke-WebRequest `
                        -Uri "http://localhost:$env:APP_PORT/api/status" `
                        -UseBasicParsing `
                        -TimeoutSec 5

                    Write-Host "Status endpoint: $($status.Content)"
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
            echo 'PIPELINE FAILED - CHECK CONSOLE OUTPUT'
        }

        always {
            echo 'Pipeline execution completed.'
        }
    }
}
