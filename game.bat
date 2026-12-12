@echo off
echo === Cleaning bin ===
if exist bin del /Q bin\*.class 2>nul

echo === Compiling ===
if not exist bin mkdir bin
javac -d bin src\*.java

echo === Running ===
java -cp bin SnakeGame

pause