@echo off
REM ============================================================
REM  jade-planning — Compilation + Lancement (Partie 4)
REM  Aucune dépendance externe requise (pas besoin de jade.jar)
REM ============================================================

echo === Compilation ===
if not exist bin mkdir bin
javac -d bin src\planning\*.java
if errorlevel 1 ( echo [ERREUR] Compilation echouee & pause & exit /b 1 )
echo [OK] Compilation reussie

echo.
echo === Lancement ===
java -cp bin planning.Main

echo.
echo [OK] rapport_coop.html genere dans le dossier courant
pause
