# ConfigBatchAndroid (Kotlin + Jetpack Compose + SAF)

Aplicativo Android nativo compatível com smartphones, TV Box (`LEANBACK_LAUNCHER`) e emuladores Android para importar, validar e gerar ficheiros `.config` em lote no formato:

```text
#personal info
#<DATA_HORA_ATUAL>
key_device_id_unitvfree=<HEX>
key_n_bt=<HEX>
key_sn_token_unitvfree=<HEX>
```

## Garantias de ficheiro
- Codificação: UTF-8 **sem BOM**.
- Quebra de linha: **LF (`\n`)** em todos os ficheiros.
- Log de controlo gerado na mesma pasta SAF: `batch_log_YYYYMMDD_HHMMSS.csv`.
- Zero caminhos hardcoded: usa Storage Access Framework (`OpenDocument` e `OpenDocumentTree`).

## Como compilar no Android Studio
1. Extraia o arquivo ZIP do projeto.
2. Abra o Android Studio (Ladybug ou mais recente) e clique em **Open** na pasta `ConfigBatchAndroid`.
3. Aguarde o Gradle Sync (JDK 17 / Android SDK 35).
4. Execute **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**.
   O APK debug será gerado em: `app/build/outputs/apk/debug/app-debug.apk`.

## Como instalar e testar no emulador / TV Box
```bash
adb devices
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.configbatch.android/.MainActivity
```

Para enviar um `.config` modelo para o emulador e selecioná-lo pelo SAF:
```bash
adb push 109_de49e7af.config /sdcard/Download/
```
