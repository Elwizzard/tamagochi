# Tamagotchi Naranja — Widget Animado para Android (HyperOS)

Widget nativo de Android usando `ViewFlipper` (sin servicios pesados, sin anuncios, sin internet y sin apps de terceros).

## Cómo compilar el APK en 2 minutos sin instalar Android Studio (GitHub Actions)

1. Crea un repositorio nuevo (puede ser **privado**) en https://github.com/new
2. Descomprime este ZIP y sube el contenido usando Git:
   ```bash
   git init
   git add .
   git commit -m "Tamagotchi widget"
   git branch -M main
   git remote add origin https://github.com/TU_USUARIO/TU_REPO.git
   git push -u origin main
   ```
3. Entra a la pestaña **Actions** en GitHub y espera ~1 a 2 minutos a que termine **Compilar APK Tamagotchi**.
4. Abre la ejecución terminada y en **Artifacts** descarga **TamagotchiNaranja-APK**.
5. Descomprime el archivo para sacar `app-debug.apk`, pásalo a tu POCO F8 Ultra e instálalo.

## Cómo compilar en tu PC (Android Studio)

1. Abre esta carpeta con Android Studio.
2. Espera a que sincronice Gradle.
3. Ve a **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

## Ajuste recomendado en HyperOS (POCO F8 Ultra)

Mantén presionado el ícono de **Tamagotchi Naranja** → **Información de la aplicación**:
- Activa **Inicio automático**.
- En **Ahorro de batería**, elige **Sin restricciones**.
