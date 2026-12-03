# SubRadar (`io.appfactory.subradar`)

**Radar offline de assinaturas, testes grátis e contas recorrentes sem login bancário, com análise de gastos.**

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

O SubRadar é um gerenciador de assinaturas e contas recorrentes para Android de código aberto e focado em privacidade, desenvolvido em Kotlin e Jetpack Compose com uma interface **Swiss Editorial Finance & Mint-Ink Ledger**. Acompanhe assinaturas ilimitadas, intercepte testes grátis antes da cobrança, normalize moedas estrangeiras offline e avalie economias anuais — tudo sem conectar contas bancárias nem enviar dados financeiros.

---

## Garantia de Privacidade e Funcionamento Offline

- **Zero logins bancários**: Nunca solicita credenciais bancárias, tokens Plaid ou leitura de caixa de entrada.
- **Zero permissão de internet no FOSS**: A variante `foss` opera 100% offline, sem análises, sem rastreadores de falhas e sem Google Play Services.
- **Persistência no dispositivo**: Assinaturas, histórico de aumentos de preço, registros de pagamento e divisão de vagas ficam armazenados localmente em Room SQLite e DataStore Preferences.

---

## Recursos Grátis vs. Pro

O SubRadar inclui um **`Modo de Prévia Grátis ↔ Pro`** integrado em **Ajustes**, permitindo testar todos os recursos inteligentes Pro instantaneamente.

| Recurso | Plano Grátis | Pro (via Modo Prévia) |
| :--- | :---: | :---: |
| Assinaturas, contas e testes grátis ilimitados offline | Sim | Sim |
| KPIs de gasto mensal e anual + barra de alocação por categoria | Sim | Sim |
| Faixa de calendário de 30 dias + deslizar para registrar pagamento | Sim | Sim |
| Suporte multimoeda com taxas de câmbio offline editáveis | Sim | Sim |
| Alertas pré-renovação e de teste (`Marcar paga`, `Adiar 24h`, `Checklist`) | Sim | Sim |
| Widget Glance na tela inicial e atalhos do aplicativo | Sim | Sim |
| Exportação de assinaturas em CSV | Sim | Sim |
| **Simulador de economia anual What-If** (cancelamentos + troca para anual) | Prévia | **Completo** |
| **Rastreador de aumentos de preço** com selos de `%` de inflação acumulada | Contagem | **Completo** |
| **Divisor de vagas para planos familiares/compartilhados** com controle de acertos | — | **Completo** |
| **Cofre local criptografado AES-256-GCM** + **Relatórios anuais em PDF e CSV** | — | **Completo** |

---

## Variantes de Distribuição (`foss` vs `play`)

| Variante | Canais alvo | Firebase / GMS / Nuvem | Compilação reproduzível |
| :--- | :--- | :--- | :--- |
| `foss` | F-Droid, IzzyOnDroid, GitHub Releases | Nenhum (100% código aberto e offline) | `dependenciesInfo` removido |
| `play` | Google Play | Login opcional com Google/E-mail, backup e sincronização na nuvem (projeto `maani-apps`, tenant `sub-radar-c4yr3`, banco Firestore `sub-radar`), com fallback local automático se não configurado | Release minificado com R8 |

---

## Compilar a partir do Código-Fonte

```bash
# Executar formatação, análise estática e testes unitários/Robolectric
./gradlew spotlessCheck detekt testFossDebugUnitTest

# Compilar APK de depuração ou release 100% open source
./gradlew assembleFossDebug
./gradlew assembleFossRelease

# Compilar APK/AAB de lançamento para o Google Play
./gradlew assemblePlayRelease
```

---

## Destaques de Arquitetura

- **Motor de domínio em Kotlin puro** (`domain/engine/`): `RecurrenceEngine` (preservação do dia-âncora mensal sem desvios, intervalos personalizados de N dias), `CurrencyNormalizer`, `BurnRateAnalyzer`, `SavingsSimulatorEngine`, `PriceHikeAnalyzer`, `SeatSplitterEngine`, `RenewalAlertPlanner`, `VaultCryptoEngine` (`PBKDF2WithHmacSHA256` + `AES/GCM/NoPadding`) e `BackupReportFormatter`.
- **Recursos nativos Android**:
  - `SubRadarWidget` (Jetpack Glance para renovações de 7 dias e alertas de teste)
  - `RenewalNotificationHelper` + `RenewalActionReceiver` (`Marcar paga` / `Adiar 24h` / `Checklist`)
  - Atalhos estáticos no launcher (`shortcuts.xml`: **Adicionar teste grátis** e **Adicionar assinatura**)

Licenciado sob a [Licença Apache 2.0](../../LICENSE).
