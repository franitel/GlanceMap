# Sincronización con el repo oficial

`main` es la base de integración: contiene upstream v1.3.0, las funciones del fork, la página de elevación de navegación y el quality gate en verde. Las ramas `sync-upstream-main` y `fix-quality-gate-debt` ya están fusionadas ahí.

## Remotos

| Remoto | URL | Uso |
|---|---|---|
| `origin` | `git@github.com:franitel/GlanceMap.git` | fork propio; push solo con autorización explícita |
| `upstream` | `https://github.com/GlanceMap/GlanceMap.git` | repo oficial; **nunca** hacer push sin autorización explícita |

## Procedimiento para una nueva versión de upstream

1. `git fetch upstream main --tags` y crear la rama desde `main`: `git checkout -b sync-upstream-<version> main`.
2. `git merge upstream/main` (merge local, no cherry-pick). Resolver conflictos **combinando** los dos lados: conservar las funciones del fork y añadir las nuevas de upstream.
3. Funciones del fork que hay que preservar siempre:
   - `WatchStorageDirs` y rutas de almacenamiento del reloj.
   - Alertas de frecuencia cardíaca y permisos de Health Connect.
   - Bottom-key y raise-to-wake.
   - Filtrado GPS del fork: **sin** motion-confidence gate; conservar el guard por timestamp de velocidad externa de upstream.
4. No mover `GpxElevationProfileDialog`; la página de elevación de navegación reutiliza sus helpers desde `navigate/ui/GuidanceElevationPage.kt`.
5. Verificación obligatoria: `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./scripts/quality-gate.sh` (debe terminar con `EXIT=0`).
6. `JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:assembleDebug --console=plain`.
7. Instalar como **actualización**: `adb -s <SERIE_ADB> install -r app/build/outputs/apk/debug/app-debug.apk`. Obtener `<SERIE_ADB>` con `adb devices`. **Nunca** usar `uninstall`: se perderían mapas, GPX y ajustes.
8. Comprobar en el reloj versión, GPX y mapas preservados; no detener una grabación activa salvo petición explícita.
9. Commit, push a `origin` y fusión en `main` (sin tocar `upstream`).

## Notas

- El `JAVA_HOME` del entorno apunta mal; usar siempre JDK 17 explícito en los comandos de arriba.
- `app/detekt-baseline.xml` y `app/lint-baseline.xml` registran deuda heredada. No relajar reglas globales: los hallazgos nuevos deben seguir fallando el gate.
- El reloj no tiene root: no usar `run-as`, `adb backup` ni `chown` sobre `ext_data_rw` para recuperar datos.
- No publicar credenciales ni tokens; usar variables de entorno o placeholders.
