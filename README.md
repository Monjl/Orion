# ORAION Android

Android app project for ORAION, with a redesigned mobile chat interface and native provider networking.

Providers included: Gemini, Groq, Anthropic Claude, Ollama (local endpoint).\nCreator identity prompt: `I was created by 7afousli9 Mohsen.` Arabic: `أنا تم تصويري من قبل 7afousli9 محسن`.

## Build an APK
This project needs Android SDK and JDK 17. The current workspace has no Android SDK/Gradle installed, so an APK cannot be compiled locally here. A GitHub Actions workflow is included to build the debug APK in the cloud.

1. Create a GitHub repository and upload this project.
2. Open **Actions** → **Build ORAION APK** → **Run workflow**.
3. When it finishes, download artifact `ORAION-debug-apk` and install `app-debug.apk` on your Android phone (allow install from this source if prompted).

Alternatively, open the folder in Android Studio and run Build → Build APK.

API keys are not persisted by the app; they are held in memory until the app process closes. Provider requests are made directly from Android. Ollama needs a reachable HTTP endpoint (localhost is the phone itself; use the LAN IP of your Ollama host if it runs on another device).
