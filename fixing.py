import os

workflow_content = """name: Build APK
on: [push, workflow_dispatch]

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
    - name: Checkout Code
      uses: actions/checkout@v4

    - name: Set up JDK 17
      uses: actions/setup-java@v4
      with:
        java-version: '17'
        distribution: 'temurin'

    - name: Setup Gradle (Pinned to 8.6 to fix AGP 8.2 incompatibility)
      uses: gradle/actions/setup-gradle@v3
      with:
        gradle-version: 8.6

    - name: Build with Gradle
      run: gradle assembleDebug

    - name: Upload APK Artifact
      uses: actions/upload-artifact@v4
      with:
        name: BleAdvLab-APK
        path: app/build/outputs/apk/debug/app-debug.apk
"""

workflow_path = ".github/workflows/build.yml"

# Pastikan folder .github/workflows ada
os.makedirs(os.path.dirname(workflow_path), exist_ok=True)

# Tulis ulang file build.yml dengan versi Gradle yang benar
with open(workflow_path, "w") as f:
    f.write(workflow_content)

print(f"[SUKSES] File {workflow_path} berhasil diperbaiki.")
print("Gradle version dikunci ke 8.6. Silakan push ulang ke GitHub.")
