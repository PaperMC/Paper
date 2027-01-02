@echo off
rem Runs the version of papercut in papercut\wrapper\papercut-wrapper.properties, and downloads it the first time.
rem To try your own build of papercut, set PAPERCUT_BINARY to it, or binary in
rem papercut-wrapper.local.properties next to that file.
setlocal

if not defined PAPERCUT_BINARY goto local
>&2 echo papercutw: using %PAPERCUT_BINARY% from PAPERCUT_BINARY
"%PAPERCUT_BINARY%" %* & goto done

:local
set "local=papercut\wrapper\papercut-wrapper.local.properties"
if not exist "%~dp0%local%" goto pinned
set "binary="
for /f "usebackq eol=# tokens=1,* delims==" %%a in ("%~dp0%local%") do (
    if "%%a"=="binary" set "binary=%%b"
)
if not defined binary (
    >&2 echo papercutw: %local% has no binary
    exit /b 1
)
set "binary=%binary:/=\%"
if not "%binary:~1,1%"==":" if not "%binary:~0,1%"=="\" set "binary=%~dp0%binary%"
>&2 echo papercutw: using %binary% from %local%
"%binary%" %* & goto done

:pinned
set "arch=%PROCESSOR_ARCHITECTURE%"
if defined PROCESSOR_ARCHITEW6432 set "arch=%PROCESSOR_ARCHITEW6432%"
set "platform="
if "%arch%"=="AMD64" set "platform=windows-x86_64"
if not defined platform (
    >&2 echo papercutw: there's no papercut for Windows %arch%
    exit /b 1
)

for /f "usebackq eol=# tokens=1,* delims==" %%a in ("%~dp0papercut\wrapper\papercut-wrapper.properties") do (
    if "%%a"=="version" set "version=%%b"
    if "%%a"=="repository" set "repository=%%b"
    if "%%a"=="sha256.%platform%" set "sha256=%%b"
)

rem The same store papercut uses
set "store=%PAPERCUT_STORE%"
if not defined store if defined LOCALAPPDATA set "store=%LOCALAPPDATA%\papercut"
if not defined store if defined USERPROFILE set "store=%USERPROFILE%\.cache\papercut"
if not defined store if defined HOME set "store=%HOME%\.cache\papercut"
if not defined store (
    >&2 echo papercutw: there's no home folder, so there's no place for the store. Set PAPERCUT_STORE
    exit /b 1
)
set "folder=%store%\bin\%version%-%sha256%"
if exist "%folder%\papercut.exe" goto run

>&2 echo Downloading papercut %version%
if not exist "%folder%" mkdir "%folder%"
set "download=%folder%\download-%RANDOM%%RANDOM%"
rem A build of a snapshot, such as 1.0-20261226.120000-3, is in the snapshot's folder.
set "path_in_repository=%version%"
for /f "tokens=1-3 delims=-" %%a in ("%version%") do if not "%%c"=="" set "path_in_repository=%%a-SNAPSHOT"
curl.exe -fsSL --retry 3 -o "%download%" "%repository%/io/papermc/papercut/%path_in_repository%/papercut-%version%-%platform%.bin"
if errorlevel 1 goto failed
rem certutil also prints the path, which has the expected hash in it, so only a whole word counts.
set "matches="
for /f %%a in ('certutil -hashfile "%download%" SHA256') do if /i "%%a"=="%sha256%" set "matches=1"
if not defined matches (
    >&2 echo papercutw: papercut %version% for %platform% doesn't have the expected hash
    goto failed
)
move /y "%download%" "%folder%\papercut.exe" > nul
if not exist "%folder%\papercut.exe" goto failed

:run
rem `papercutw wrapper` replaces this file while it runs, and every version has the :done label.
"%folder%\papercut.exe" %* & goto done

:failed
if exist "%download%" del "%download%"
exit /b 1

:done
exit /b %errorlevel%
