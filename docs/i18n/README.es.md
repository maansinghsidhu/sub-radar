# SubRadar (`io.appfactory.subradar`)

**Radar de suscripciones, pruebas gratuitas y facturas recurrentes sin conexión y sin accesos bancarios, con análisis de gasto real.**

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

SubRadar es un gestor de suscripciones y facturas recurrentes para Android de código abierto y centrado en la privacidad, desarrollado en Kotlin y Jetpack Compose con una estética **Swiss Editorial Finance & Mint-Ink Ledger**. Controla suscripciones ilimitadas, detecta pruebas gratuitas antes de su conversión, normaliza divisas extranjeras sin conexión y calcula tu ahorro anual — todo sin vincular cuentas bancarias ni subir registros financieros.

---

## Garantía de Privacidad y Uso Sin Conexión

- **Cero inicios bancarios**: Nunca solicita credenciales bancarias, tokens de Plaid ni acceso a tu correo electrónico.
- **Cero permiso de internet en FOSS**: La variante `foss` funciona 100 % sin conexión, sin analíticas, sin rastreadores de fallos y sin Google Play Services.
- **Persistencia en el dispositivo**: Las suscripciones, el historial de subidas de precio, los registros de pago y los repartos familiares viven localmente en Room SQLite y DataStore Preferences.

---

## Funciones Gratis vs. Pro

SubRadar incluye un **`Modo de Vista Previa Gratis ↔ Pro`** integrado directamente en **Ajustes**, que te permite explorar y probar al instante todas las capacidades inteligentes Pro.

| Capacidad | Nivel Gratis | Pro (vía Vista Previa) |
| :--- | :---: | :---: |
| Suscripciones, facturas y pruebas gratuitas ilimitadas sin conexión | Sí | Sí |
| Indicadores de gasto mensual y anual + barra de asignación por categoría | Sí | Sí |
| Franja de calendario de 30 días + deslizar para registrar pago | Sí | Sí |
| Soporte multidivisa con tasas de cambio offline editables | Sí | Sí |
| Alertas previas a renovación y prueba (`Marcar pagada`, `Posponer 24h`, `Lista de cancelación`) | Sí | Sí |
| Widget de inicio Jetpack Glance y accesos directos de la app | Sí | Sí |
| Exportación de suscripciones en CSV | Sí | Sí |
| **Simulador de ahorro anual What-If** (combinaciones de cancelación + cambio a anual) | Vista previa | **Completo** |
| **Rastreador de subidas de precio** con insignias de `%` de inflación acumulada | Resumen | **Completo** |
| **Divisor de plazas para planes familiares/compartidos** con seguimiento de saldos | — | **Completo** |
| **Bóveda local cifrada AES-256-GCM** + **Informes anuales de gastos en PDF y CSV** | — | **Completo** |

---

## Variantes de Distribución (`foss` vs `play`)

| Variante | Canales objetivo | Firebase / GMS / Nube | Compilación reproducible |
| :--- | :--- | :--- | :--- |
| `foss` | F-Droid, IzzyOnDroid, GitHub Releases | Ninguno (100 % código abierto y offline) | `dependenciesInfo` eliminado |
| `play` | Google Play | Inicio de sesión opcional con Google/Correo, copia y sincronización en la nube (proyecto Firebase `maani-apps`, tenant `sub-radar-c4yr3`, base Firestore `sub-radar`), con respaldo local automático si no está configurado | Release minificado con R8 |

---

## Compilar desde el Código Fuente

```bash
# Ejecutar formato, análisis estático y pruebas unitarias/Robolectric
./gradlew spotlessCheck detekt testFossDebugUnitTest

# Compilar APK de depuración o release 100 % open source
./gradlew assembleFossDebug
./gradlew assembleFossRelease

# Compilar APK/AAB de lanzamiento para Google Play
./gradlew assemblePlayRelease
```

---

## Aspectos Destacados de Arquitectura

- **Motor de dominio en Kotlin puro** (`domain/engine/`): `RecurrenceEngine` (preservación del día de anclaje mensual sin deriva, intervalos personalizados de N días), `CurrencyNormalizer`, `BurnRateAnalyzer`, `SavingsSimulatorEngine`, `PriceHikeAnalyzer`, `SeatSplitterEngine`, `RenewalAlertPlanner`, `VaultCryptoEngine` (`PBKDF2WithHmacSHA256` + `AES/GCM/NoPadding`) y `BackupReportFormatter`.
- **Superpoderes nativos de Android**:
  - `SubRadarWidget` (Jetpack Glance para renovaciones de 7 días y alertas de prueba)
  - `RenewalNotificationHelper` + `RenewalActionReceiver` (`Marcar pagada` / `Posponer 24h` / `Lista de cancelación`)
  - Accesos directos estáticos del lanzador (`shortcuts.xml`: **Añadir prueba gratuita** y **Añadir suscripción**)

Licenciado bajo [Apache License 2.0](../../LICENSE).
