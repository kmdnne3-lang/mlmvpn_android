# MLM VPN Lite

نسخه سبک و مستقل از بخش VPN پروژه mlmvpn — با موتور Xray که دقیقاً مثل خود mlmvpn وصل می‌شود
(`initCoreEnv → newCoreController → startLoop(config, fd)` با inbound تایپ tun).

ساختار:
- `app/src/main/java/com/mlmvpn/lite/XrayEngine.kt` — اتصال موتور (عین wiring پروژه mlmvpn)
- `app/src/main/java/com/mlmvpn/lite/XrayConfig.kt` — تولید JSON کانفیگ (مثل XrayJsonGenerator خود mlmvpn: inbound tun + mixed + routing ایران)
- `app/src/main/java/com/mlmvpn/lite/LiteVpnService.kt` — سرویس VPN (TUN با همان پارامترهای MyVpnService خود mlmvpn)
- `app/src/main/java/com/mlmvpn/lite/ConfigParser.kt` + `LinkUri.kt` + `B64.kt` — پارس vless/vmess/trojan/ss
- `app/src/main/java/com/mlmvpn/lite/ProfileStore.kt` — پروفایل‌ها و اشتراک‌ها
- `app/src/test/.../ParserAndConfigTest.kt` — تست‌های JVM پارسر و کانفیگ

بیلد لوکال:
```bash
bash scripts/prepare-lite-libs.sh   # libv2ray.aar + geoip/geosite.dat (عمومی)
./gradlew :app:testReleaseUnitTest :app:assembleRelease
```

CI: `.github/workflows/lite.yml` روی شاخه `lite` — امضا با ۴ سکرت `LITE_KEYSTORE_*`.
