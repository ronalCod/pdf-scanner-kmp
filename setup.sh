#!/usr/bin/env bash
set -e

echo "=== PDF Scanner — Setup ==="
echo ""

# 1. Vérifier que Gradle est installé
if ! command -v gradle &> /dev/null; then
    echo "Gradle non trouvé. Installation via SDKMAN recommandée :"
    echo "  curl -s 'https://get.sdkman.io' | bash"
    echo "  sdk install gradle 8.9"
    exit 1
fi

echo "Gradle trouvé : $(gradle --version | head -1)"
echo ""

# 2. Générer le wrapper Gradle
echo "Génération du wrapper Gradle..."
gradle wrapper --gradle-version 8.9 --distribution-type bin
echo "Wrapper créé."
echo ""

# 3. Build Android (debug APK)
echo "Compilation du projet Android..."
./gradlew :composeApp:assembleDebug

echo ""
echo "=== Build terminé ! ==="
echo ""
echo "APK Android : composeApp/build/outputs/apk/debug/composeApp-debug.apk"
echo ""
echo "Pour installer sur un appareil Android connecté :"
echo "  ./gradlew :composeApp:installDebug"
echo ""
echo "Pour iOS :"
echo "  1. Ouvre Android Studio ou IntelliJ IDEA avec le plugin KMP"
echo "  2. Va dans le menu : Tools > Kotlin Multiplatform > Open iOS App in Xcode"
echo "  3. Ou crée un projet Xcode manuellement et référence le framework ComposeApp"
echo ""
echo "Fichiers source :"
echo "  - Code commun (Android + iOS) : composeApp/src/commonMain/"
echo "  - Code Android spécifique     : composeApp/src/androidMain/"
echo "  - Code iOS spécifique         : composeApp/src/iosMain/"
echo "  - App iOS Swift               : iosApp/iosApp/"
