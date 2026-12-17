#!/bin/sh
#
# Compila el módulo Kotlin Multiplatform `shared` como XCFramework y lo copia
# dentro del paquete Swift local (iosApp/Packages/Core/SharedKMP), que es de
# donde lo consumen los módulos iOS (`import Shared`).
#
# Uso (desde cualquier carpeta):
#   iosApp/scripts/build-shared-xcframework.sh            # Debug (por defecto)
#   iosApp/scripts/build-shared-xcframework.sh Release
#
# Xcode lo ejecuta también como "pre-action" del scheme iosApp, con la
# configuración activa ($CONFIGURATION).
#
# Para acelerar los builds:
#   - En Debug, si Xcode compila solo la arquitectura activa (ONLY_ACTIVE_ARCH=YES,
#     lo normal al pulsar Run), se compila UN solo slice de Kotlin/Native según
#     el destino: iPhone físico → iosArm64; simulador en Mac Apple Silicon →
#     iosSimulatorArm64; simulador en Mac Intel → iosX64.
#   - En Release, o si no se puede deducir el destino (p. ej. al ejecutarlo a
#     mano desde la terminal), se compila el XCFramework completo.
#   - El XCFramework solo se copia a Packages si cambió, para que SPM no
#     invalide y recompile todos los paquetes que hacen `import Shared`.
#
set -e

CONFIG="${1:-${CONFIGURATION:-Debug}}"
case "$CONFIG" in
  Release*) VARIANT="Release"; OUT_DIR="release" ;;
  *)        VARIANT="Debug";   OUT_DIR="debug" ;;
esac

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
IOS_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
ROOT_DIR="$(cd "$IOS_DIR/.." && pwd)"
DEST_DIR="$IOS_DIR/Packages/Core/SharedKMP"

# Nota: NO se respeta OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED aquí. Esa variable la
# inyecta Android Studio / el plugin KMP (y Xcode la hereda si se abre desde ahí)
# y hacía que este script terminara sin compilar, dejando en Packages un
# Shared.xcframework viejo (con IS_DEBUG=false => URL de producción) tanto en
# Debug como en Release. Este XCFramework no lo genera el IDE, así que siempre
# hay que compilarlo.
echo "Configuración Xcode: ${CONFIGURATION:-<no definida>} → variante Gradle: $VARIANT"

# --- ¿Qué slice de Kotlin/Native hace falta? --------------------------------
TARGET=""
if [ "$VARIANT" = "Debug" ] && [ "${ONLY_ACTIVE_ARCH:-}" = "YES" ]; then
  case "${PLATFORM_NAME:-}" in
    iphoneos)
      TARGET="IosArm64" ;;
    iphonesimulator)
      MAC_ARCH="${NATIVE_ARCH_ACTUAL:-$(uname -m)}"
      case "$MAC_ARCH" in
        arm64)  TARGET="IosSimulatorArm64" ;;
        x86_64) TARGET="IosX64" ;;
      esac ;;
  esac
fi

cd "$ROOT_DIR"
TMP_DIR="$ROOT_DIR/shared/build/XCFrameworks/tmp-$$"
trap 'rm -rf "$TMP_DIR"' EXIT

if [ -n "$TARGET" ]; then
  echo "▶︎ Compilando solo el slice $TARGET (Debug, arquitectura activa)…"
  ./gradlew ":shared:linkDebugFramework${TARGET}" -Pios.configuration=Debug

  # Gradle nombra los directorios de salida con el target en minúscula inicial.
  TARGET_DIR="$(echo "$TARGET" | cut -c1 | tr 'A-Z' 'a-z')$(echo "$TARGET" | cut -c2-)"
  FRAMEWORK="$ROOT_DIR/shared/build/bin/$TARGET_DIR/debugFramework/Shared.framework"
  if [ ! -d "$FRAMEWORK" ]; then
    echo "error: no se encontró $FRAMEWORK" >&2
    exit 1
  fi

  mkdir -p "$TMP_DIR"
  xcodebuild -create-xcframework -framework "$FRAMEWORK" \
    -output "$TMP_DIR/Shared.xcframework" > /dev/null
  SRC="$TMP_DIR/Shared.xcframework"
else
  echo "▶︎ Compilando Shared.xcframework completo ($VARIANT)…"
  ./gradlew ":shared:assembleShared${VARIANT}XCFramework" -Pios.configuration="$VARIANT"
  SRC="$ROOT_DIR/shared/build/XCFrameworks/$OUT_DIR/Shared.xcframework"
fi

if [ ! -d "$SRC" ]; then
  echo "error: no se encontró $SRC" >&2
  exit 1
fi

# Deja en el log qué URL quedó compilada, y falla si no coincide con la
# configuración (evita subir a la tienda un build apuntando a desarrollo).
BUILD_CONFIG="$ROOT_DIR/shared/build/generated/sources/buildConfig/main/com/pizzza/pizzzaapp/shared/BuildConfig.kt"
if grep -q "IS_DEBUG: Boolean = true" "$BUILD_CONFIG" 2>/dev/null; then
  echo "ℹ︎ IS_DEBUG=true → URL de DESARROLLO"
  if [ "$VARIANT" = "Release" ]; then
    echo "error: build Release compilado con IS_DEBUG=true (URL de desarrollo)" >&2
    exit 1
  fi
else
  echo "ℹ︎ IS_DEBUG=false → URL de PRODUCCIÓN"
fi

# --- Copiar solo si cambió --------------------------------------------------
if [ -d "$DEST_DIR/Shared.xcframework" ] && diff -rq "$SRC" "$DEST_DIR/Shared.xcframework" > /dev/null 2>&1; then
  echo "✔︎ Shared.xcframework sin cambios; no se copia."
  exit 0
fi

mkdir -p "$DEST_DIR"
rm -rf "$DEST_DIR/Shared.xcframework"
cp -R "$SRC" "$DEST_DIR/Shared.xcframework"
echo "✔︎ Shared.xcframework copiado en $DEST_DIR"
