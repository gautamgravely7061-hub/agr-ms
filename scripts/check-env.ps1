# Verify required local development tools on Windows
Write-Host "=== Environment Check ===" -ForegroundColor Cyan

$checks = @(
    @{ Name = "Java";   Cmd = "java";    Args = "-version" },
    @{ Name = "Javac";  Cmd = "javac";   Args = "-version" },
    @{ Name = "Node";   Cmd = "node";    Args = "-v" },
    @{ Name = "npm";    Cmd = "npm.cmd"; Args = "-v" },
    @{ Name = "MySQL";  Cmd = "mysql";   Args = "--version" },
    @{ Name = "Git";    Cmd = "git";     Args = "--version" },
    @{ Name = "Python"; Cmd = "py";      Args = "--version" }
)

foreach ($c in $checks) {
    $found = Get-Command $c.Cmd -ErrorAction SilentlyContinue
    if ($null -eq $found) {
        Write-Host ("[MISSING] " + $c.Name + " (" + $c.Cmd + " not found on PATH)") -ForegroundColor Yellow
    } else {
        Write-Host ("[OK]      " + $c.Name + " -> " + $found.Source) -ForegroundColor Green
    }
}
