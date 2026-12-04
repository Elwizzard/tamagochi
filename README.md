# Tamagotchi AI — Pack 3 en 1 (Claude, ChatGPT y Gemini)

Widgets animados nativos de Android usando `ViewFlipper` (sin servicios en segundo plano, sin anuncios, sin permiso de internet y con consumo mínimo de batería).

## Incluye 3 widgets independientes en el mismo APK
- **Tamagotchi Claude** (naranja pixel art + corazón)
- **Tamagotchi ChatGPT** (verde esmeralda pixel art + burbuja de chat `...`)
- **Tamagotchi Gemini** (estrella pixel art azul-violeta + destellos)

## Cómo actualizar tu repo de GitHub y compilar el nuevo APK

1. Borra los archivos viejos de tu carpeta local (dejando la carpeta oculta `.git`) y pega el contenido de este ZIP.
2. En Git Bash, sube la actualización:
   ```bash
   git add -A
   git commit -m "Pack 3 en 1: Claude, ChatGPT y Gemini"
   git push
   ```
3. Entra a la pestaña **Actions** en GitHub y descarga el nuevo artifact **`TamagotchiAI-APK`**.
4. Si ya tenías instalado el APK anterior compilado desde Actions, desinstálalo primero en tu POCO F8 Ultra e instala el nuevo `app-debug.apk` (Android pide esto porque GitHub Actions genera una firma debug nueva en cada compilación).
