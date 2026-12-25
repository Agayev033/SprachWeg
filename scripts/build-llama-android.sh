#!/usr/bin/env bash
# Cross-compiles ggml-org/llama.cpp + SprachWeg's JNI bridge into app/src/main/jniLibs/<abi>/libsprachweg_llama.so
# Usage:
#   ./scripts/build-llama-android.sh
#   ./scripts/build-llama-android.sh --abis "arm64-v8a,x86_64" --build-apk
# Environment overrides:
#   ANDROID_NDK_HOME  Path to Android NDK (auto-detected under ANDROID_HOME/ANDROID_SDK_ROOT if unset)
#   LLAMA_CPP_REF     Git tag/branch/commit for llama.cpp (default: master)
#   API_LEVEL         Android native API level (default: 24)
#   BUILD_TYPE        CMake build type (default: Release)

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
THIRD_PARTY_DIR="${ROOT_DIR}/third_party"
LLAMA_DIR="${THIRD_PARTY_DIR}/llama.cpp"
JNI_SRC_DIR="${ROOT_DIR}/native/llama_jni"
JNI_LIBS_DIR="${ROOT_DIR}/app/src/main/jniLibs"

ABIS="arm64-v8a"
API_LEVEL="${API_LEVEL:-24}"
BUILD_TYPE="${BUILD_TYPE:-Release}"
LLAMA_CPP_REF="${LLAMA_CPP_REF:-master}"
BUILD_APK=false
CLEAN_BUILD=false

while [[ $# -gt 0 ]]; do
  case "$1" in
    --abis)
      ABIS="$2"
      shift 2
      ;;
    --api)
      API_LEVEL="$2"
      shift 2
      ;;
    --ref)
      LLAMA_CPP_REF="$2"
      shift 2
      ;;
    --build-apk)
      BUILD_APK=true
      shift
      ;;
    --clean)
      CLEAN_BUILD=true
      shift
      ;;
    -h|--help)
      sed -n '2,11p' "${BASH_SOURCE[0]}"
      exit 0
      ;;
    *)
      echo "Unknown option: $1" >&2
      exit 1
      ;;
  esac
done

# Locate Android NDK.
if [[ -z "${ANDROID_NDK_HOME:-}" ]]; then
  SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
  if [[ -n "${SDK_ROOT}" && -d "${SDK_ROOT}/ndk" ]]; then
    ANDROID_NDK_HOME="$(find "${SDK_ROOT}/ndk" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)"
  fi
fi

if [[ -z "${ANDROID_NDK_HOME:-}" || ! -f "${ANDROID_NDK_HOME}/build/cmake/android.toolchain.cmake" ]]; then
  echo "ERROR: Android NDK not found. Install NDK via Android Studio SDK Manager or set ANDROID_NDK_HOME." >&2
  exit 1
fi

echo "==> Using Android NDK: ${ANDROID_NDK_HOME}"

# Locate cmake and ninja (prefer SDK bundled cmake if installed).
CMAKE_BIN="$(command -v cmake || true)"
NINJA_BIN="$(command -v ninja || true)"
SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "${CMAKE_BIN}" && -n "${SDK_ROOT}" && -d "${SDK_ROOT}/cmake" ]]; then
  CMAKE_BIN="$(find "${SDK_ROOT}/cmake" -type f -name cmake | sort -V | tail -n 1 || true)"
fi
if [[ -z "${NINJA_BIN}" && -n "${SDK_ROOT}" && -d "${SDK_ROOT}/cmake" ]]; then
  NINJA_BIN="$(find "${SDK_ROOT}/cmake" -type f -name ninja | sort -V | tail -n 1 || true)"
fi
if [[ -z "${CMAKE_BIN}" ]]; then
  echo "ERROR: cmake not found. Install CMake 3.22+ via SDK Manager or system package manager." >&2
  exit 1
fi

# Fetch llama.cpp if not already present.
mkdir -p "${THIRD_PARTY_DIR}"
if [[ ! -f "${LLAMA_DIR}/CMakeLists.txt" ]]; then
  echo "==> Cloning ggml-org/llama.cpp (${LLAMA_CPP_REF})..."
  git clone --depth 1 --branch "${LLAMA_CPP_REF}" https://github.com/ggml-org/llama.cpp.git "${LLAMA_DIR}"
else
  echo "==> Using existing llama.cpp checkout at ${LLAMA_DIR}"
fi

# Build each requested ABI.
IFS=',' read -r -a ABI_LIST <<< "${ABIS}"
GENERATOR_ARGS=()
if [[ -n "${NINJA_BIN}" ]]; then
  GENERATOR_ARGS=(-G "Ninja" "-DCMAKE_MAKE_PROGRAM=${NINJA_BIN}")
fi

for ABI in "${ABI_LIST[@]}"; do
  ABI="$(echo "${ABI}" | xargs)"
  BUILD_DIR="${ROOT_DIR}/build/llama_android/${ABI}"
  OUT_DIR="${JNI_LIBS_DIR}/${ABI}"

  if [[ "${CLEAN_BUILD}" == true ]]; then
    rm -rf "${BUILD_DIR}"
  fi

  echo "==> Configuring llama.cpp + JNI bridge for ${ABI} (android-${API_LEVEL}, ${BUILD_TYPE})..."
  "${CMAKE_BIN}" \
    -S "${JNI_SRC_DIR}" \
    -B "${BUILD_DIR}" \
    "${GENERATOR_ARGS[@]}" \
    -DCMAKE_TOOLCHAIN_FILE="${ANDROID_NDK_HOME}/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI="${ABI}" \
    -DANDROID_PLATFORM="android-${API_LEVEL}" \
    -DCMAKE_BUILD_TYPE="${BUILD_TYPE}" \
    -DLLAMA_CPP_DIR="${LLAMA_DIR}"

  echo "==> Compiling libsprachweg_llama.so for ${ABI}..."
  "${CMAKE_BIN}" --build "${BUILD_DIR}" --target sprachweg_llama --parallel

  mkdir -p "${OUT_DIR}"
  SO_FILE="${BUILD_DIR}/libsprachweg_llama.so"
  if [[ ! -f "${SO_FILE}" ]]; then
    SO_FILE="$(find "${BUILD_DIR}" -name 'libsprachweg_llama.so' | head -n 1 || true)"
  fi
  if [[ -z "${SO_FILE}" || ! -f "${SO_FILE}" ]]; then
    echo "ERROR: libsprachweg_llama.so was not produced for ${ABI}." >&2
    exit 1
  fi

  cp -f "${SO_FILE}" "${OUT_DIR}/libsprachweg_llama.so"
  echo "==> Installed ${OUT_DIR}/libsprachweg_llama.so ($(du -h "${OUT_DIR}/libsprachweg_llama.so" | cut -f1))"
done

if [[ "${BUILD_APK}" == true ]]; then
  echo "==> Building debug APK with bundled llama.cpp runtime..."
  (cd "${ROOT_DIR}" && ./gradlew :app:assembleDebug)
  echo "==> APK ready at app/build/outputs/apk/debug/app-debug.apk"
else
  echo "==> Done. Run './gradlew :app:assembleDebug' to package libsprachweg_llama.so into the APK."
fi
