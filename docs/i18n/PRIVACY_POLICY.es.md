# SubRadar — Política de Privacidad

**Última actualización:** 2026-12-03 · **ID de paquete:** `io.appfactory.subradar`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | **Español** | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Cero Inicios Bancarios y Libro Local Primero
SubRadar almacena tus suscripciones, alertas de prueba, registros de pago, tasas de cambio y repartos de plazas **100 % localmente en tu dispositivo** mediante Room SQLite y DataStore Preferences. SubRadar nunca solicita credenciales bancarias, tokens de Plaid ni acceso a tu bandeja de correo.

## 2. Cero Anuncios y Cero Rastreadores
SubRadar no contiene **ningún SDK publicitario**, **ninguna analítica de comportamiento** ni **ninguna biblioteca de rastreo de terceros**.

## 3. Modo Sin Conexión de Código Abierto (Variante `foss`)
La compilación de código abierto `foss` (distribuida en F-Droid, IzzyOnDroid y GitHub Releases) declara **cero permiso `INTERNET`** y no incluye Google Play Services ni SDKs de Firebase. Tu libro contable y exportaciones permanecen exclusivamente en tu dispositivo.

## 4. Sincronización Opcional en la Nube (Variante `play`)
El inicio de sesión es estrictamente opcional. Si eliges iniciar sesión con Google o Correo/Contraseña en la versión de Google Play, tu respaldo y preferencias se sincronizan bajo tu ID privado dentro del tenant aislado de SubRadar (`sub-radar-c4yr3`) y la base de datos Firestore (`sub-radar`). Puedes cerrar sesión en un toque o eliminar permanentemente tu cuenta en la nube y copias sincronizadas en cualquier momento desde **Ajustes**.

## 5. Control de Almacenamiento Local y Portabilidad de Datos
Tienes control total sobre tus datos en todo momento:
- Exporta tus suscripciones o resúmenes anuales de gastos en CSV, PDF imprimible o archivos de **bóveda cifrada AES-256-GCM** directamente desde la app.
- Limpia los archivos de exportación en caché o borra todas las suscripciones locales con un toque.
- Elimina permanentemente tu cuenta en la nube directamente dentro de **Ajustes**.

## 6. Estimaciones Financieras Informativas
Los totales de gasto, conversiones de divisas sin conexión y simulaciones de ahorro anual What-If son estimaciones informativas basadas en los importes y tasas que configures. Eres responsable de conservar las contraseñas y copias de tus archivos de bóveda cifrados.
