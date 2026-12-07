# PixelBot: Widgets y Arcade (v5.1 — Edición Google Play)

Aplicación nativa para Android en Kotlin puro, 100 % libre de marcas de terceros, sin anuncios, sin compras integradas y sin permiso de internet.

## Contenido incluido
- **7 personajes originales + creador desde galería:** Coralín, Mentabot, Nova, Prisma, Baleo, Aero, Octomichi y Tu Mascota.
- **17 widgets animados e interactivos:** 4 widgets individuales, Barra 3 en 1, Reloj con Mascota, Rotativo, Monitor de Batería, Modo Programador, Consola Retro (LCD/OLED con Mimar, Alimentar y Piedra-Papel-Tijera), Atajos Rápidos, Nota Rápida, Temporizador de Enfoque (25m/5m), Cuenta Regresiva y 3 widgets jugables (**Gato 3×3**, **Adivina el Lado** y **¡Atrapa el Bug!**).
- **Sala Arcade a 60 FPS:** Bug Runner, Lluvia de RAM y Tacos, Vuelo Pixel, Eco Memoria y Snake Retro (LCD/OLED), con XP, récords y medallas.
- **Extras nativos:** Evolución y guardarropa, 4 escenarios pixel art, Fondo de pantalla animado interactivo, Mascota Flotante opcional y botón en Panel de Ajustes Rápidos.

## Compilar el `.aab` firmado para Google Play Console (GitHub Actions)

1. Genera tu llave de firma una sola vez (fuera del repositorio):
   ```bash
   keytool -genkeypair -v -keystore release-keystore.jks -keyalg RSA -keysize 2048 -validity 10000 -alias pixelbot
   base64 -w 0 release-keystore.jks > keystore_base64.txt
   ```
2. En **GitHub → Settings → Secrets and variables → Actions**, agrega los 4 secrets:
   - `KEYSTORE_BASE64`
   - `KEYSTORE_PASSWORD`
   - `KEY_ALIAS` (`pixelbot`)
   - `KEY_PASSWORD`
3. Haz `git push`: GitHub Actions ejecutará `gradle bundleRelease assembleRelease` y subirá tanto **`PixelBot-v5.1-PlayStore.aab`** (listo para subir a Google Play Console) como **`PixelBot-v5.1.apk`** (para instalar directo en tu teléfono).
