# Flam Edge Viewer

Minimal Android + OpenCV (C++) + OpenGL ES pipeline with a TypeScript web viewer.

## Features
- Android Camera2 feed via `TextureView` and `ImageReader` (YUV_420_888)
- JNI bridge to native C++ for grayscale/Canny edge detection using OpenCV
- OpenGL ES 2.0 renderer (`GLSurfaceView`) displays processed RGBA frames
- TypeScript web viewer loads a sample processed frame, shows FPS and resolution

## Project Structure
- `app/` — Android app (Kotlin)
  - `src/main/cpp/` — C++ sources, `CMakeLists.txt`
  - `src/main/java/com/flam/edgeviewer/` — Camera2, JNI bridge, GL view
- `jni/` — Native dependencies
  - `third_party/opencv` — Place OpenCV Android SDK here (see below)
- `gl/` — (reserved per spec; GL classes live under `app` package)
- `web/` — TypeScript viewer (`tsconfig.json`, `src/main.ts`, `index.html`)

## Android Setup
1. Install NDK and CMake in Android Studio (SDK Manager  SDK Tools).
2. Download OpenCV Android SDK and place/copy it under:
   - `jni/third_party/opencv` (or update `OpenCV_DIR` in `app/src/main/cpp/CMakeLists.txt`).
3. Open the project in Android Studio, let Gradle sync.
4. Build and run on a device. Grant camera permission.

### Notes
- Native C++ checks for OpenCV headers via `__has_include`. If not present, it falls back to grayscale expand without Canny.
- To export a real processed frame from device:
  - Add code to write the RGBA/PNG to `getExternalFilesDir(null)` and then pull via ADB:
    ```bash
    adb pull /sdcard/Android/data/com.flam.edgeviewer/files/out.png web/sample.png
    ```

## Web Viewer
Requires Node.js. From `web/`:
```bash
npm install
npm run build
# open index.html in a browser (uses ./dist/main.js)
```
The page auto-loads `web/sample.png`. You can also paste a `data:` URI and click Apply.

## Architecture Overview
1. Camera frames arrive as YUV (`ImageReader`). We take the Y plane (grayscale).
2. JNI sends the Y buffer to C++ (`processFrameToRgbaInto`).
3. C++ runs Canny (optional) and returns RGBA into a direct buffer.
4. OpenGL uploads the RGBA buffer as a 2D texture and renders a fullscreen quad.
5. Web viewer is decoupled; it displays a sample processed frame with stats.

## Scripts
- Android: build/run via Android Studio.
- Web: `npm run build` compiles TS  JS (`dist/`).

## Git
Meaningful commits for each module were made. To publish:
```bash
git remote add origin <YOUR_REPO_URL>
git push -u origin main
```
