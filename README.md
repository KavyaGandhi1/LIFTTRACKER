# Lift Tracker (Android widget + app)

Home-screen widget (gauge for your latest-logged lift + progress cards for the other two)
that opens a full app: goals with progress bars and target setting for all 3 lifts,
a progress chart, set logging, and history with PR flags.

## Run on your phone (Android Studio)
1. Android Studio -> Open -> select this folder. Wait for Gradle sync.
2. Phone: Settings > About phone > Software information > tap Build number 7x,
   then Developer options > USB debugging ON. Plug in via USB, tap Allow.
3. Pick your phone in the device dropdown and press Run.
4. Long-press the home screen > Widgets > "Lift Tracker" > drag it out.

## Build an installable APK
    ./gradlew assembleRelease          (Windows: gradlew.bat assembleRelease)
APK: app/build/outputs/apk/release/app-release.apk
Install: copy to phone and tap it, or `adb install -r app-release.apk`.

## Build in the cloud (no Android Studio needed)
Push this folder to a GitHub repo. Actions > "Build APK" > download the
LiftTracker-apk artifact.
