# SubRadar — Política de Privacidade

**Última atualização:** 2026-12-03 · **ID do pacote:** `io.appfactory.subradar`

> **Idiomas:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | **Português (Brasil)** | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Zero Logins Bancários e Registro Local Primeiro
O SubRadar armazena suas assinaturas, alertas de teste, históricos de pagamento, taxas de câmbio e divisões de vagas **100% localmente no seu dispositivo** usando Room SQLite e DataStore Preferences. O SubRadar nunca solicita credenciais bancárias, tokens Plaid ou acesso à sua caixa de e-mail.

## 2. Zero Anúncios e Zero Rastreadores
O SubRadar não contém **nenhum SDK de publicidade**, **nenhuma análise comportamental** e **nenhuma biblioteca de rastreamento de terceiros**.

## 3. Modo Offline de Código Aberto (Variante `foss`)
A compilação de código aberto `foss` (distribuída no F-Droid, IzzyOnDroid e GitHub Releases) declara **zero permissão `INTERNET`** e não inclui Google Play Services nem SDKs do Firebase. Seu livro de gastos e exportações permanecem exclusivamente no seu dispositivo.

## 4. Sincronização Opcional na Nuvem (Variante `play`)
O login é estritamente opcional. Se você optar por entrar com Google ou E-mail/Senha na edição do Google Play, seu backup e preferências serão sincronizados sob seu ID privado no tenant isolado do SubRadar (`sub-radar-c4yr3`) e no banco Firestore (`sub-radar`). Você pode sair com um toque ou excluir permanentemente sua conta na nuvem e backups a qualquer momento em **Ajustes**.

## 5. Controle de Armazenamento Local e Portabilidade
Você tem controle total sobre seus dados a qualquer momento:
- Exporte suas assinaturas ou resumos anuais de despesas em CSV, PDF imprimível ou arquivos de **cofre criptografado AES-256-GCM** diretamente pelo aplicativo.
- Limpe arquivos temporários do cache de exportação ou apague todas as assinaturas locais com um toque.
- Exclua permanentemente sua conta na nuvem diretamente em **Ajustes**.

## 6. Estimativas Financeiras Informativas
Totais de gasto, conversões de moeda offline e simulações de economia anual What-If são estimativas informativas baseadas nos valores e cotações configurados por você. Você é responsável por guardar senhas e backups dos arquivos de cofre criptografados.
