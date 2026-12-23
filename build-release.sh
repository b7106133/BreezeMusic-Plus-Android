#!/usr/bin/env bash
# 本地出 release 包（需 JDK 17 + Android SDK 34 + build-tools 34.0.0）
# 环境变量：JAVA_HOME / ANDROID_HOME，或提供 local.properties 里的 sdk.dir
set -euo pipefail
cd "$(dirname "$0")"

# 1) 签名配置：keystore.properties 不入库，首次构建先生成 keystore
if [ ! -f keystore.properties ]; then
  echo "== 生成签名密钥 =="
  mkdir -p app/keystore
  keytool -genkeypair -v \
    -keystore app/keystore/breezemusic-phone.jks \
    -alias breezemusic -keyalg RSA -keysize 4096 -validity 36500 \
    -storepass "${KS_PASS:-breeze2026}" -keypass "${KS_PASS:-breeze2026}" \
    -dname "CN=BreezeMusic Fork, O=Concept Music, C=CN"
  cat > keystore.properties <<EOP
phone.storeFile=keystore/breezemusic-phone.jks
phone.storePassword=${KS_PASS:-breeze2026}
phone.keyAlias=breezemusic
phone.keyPassword=${KS_PASS:-breeze2026}
tablet.storeFile=keystore/breezemusic-phone.jks
tablet.storePassword=${KS_PASS:-breeze2026}
tablet.keyAlias=breezemusic
tablet.keyPassword=${KS_PASS:-breeze2026}
EOP
fi

# 2) 内存参数不可省：-Xmx3g + kotlin 2g，否则 daemon 会被 OOM 杀掉
gradle :app:assemblePhoneRelease --console=plain \
  -Dorg.gradle.jvmargs="-Xmx3g -XX:MaxMetaspaceSize=768m" \
  -Pkotlin.daemon.jvmargs="-Xmx2g"

mkdir -p dist
cp app/build/outputs/apk/phone/release/app-phone-release.apk dist/BreezeMusic-1.8.0-kugou-phone.apk
"${ANDROID_HOME:?}/build-tools/34.0.0/apksigner" verify --print-certs dist/BreezeMusic-1.8.0-kugou-phone.apk
sha256sum dist/BreezeMusic-1.8.0-kugou-phone.apk
