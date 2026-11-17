@echo off
setlocal
set "MAVEN_PROJECTBASEDIR=%~dp0"
if not exist "%MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.jar" (
  echo Maven Wrapper JAR is missing: %MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.jar 1>&2
  exit /b 1
)
java "-Dmaven.multiModuleProjectDirectory=%MAVEN_PROJECTBASEDIR%" -classpath "%MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.jar" org.apache.maven.wrapper.MavenWrapperMain %*
exit /b %ERRORLEVEL%
