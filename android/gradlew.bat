@rem
@rem Gradle startup script for Windows
@rem
@if "%DEBUG%"=="" @echo off
set APP_HOME=%~dp0
if exist "%APP_HOME%gradle\wrapper\gradle-wrapper.jar" (
    java -Xmx64m -Xms64m -classpath "%APP_HOME%gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain %*
) else (
    gradle -p "%APP_HOME%" %*
)
