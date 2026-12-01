package io.appfactory.subradar.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Swiss Editorial Finance & Mint-Ink Ledger Palette
val AlabasterPaper = Color(0xFFF8FAFC)
val PureSheet = Color(0xFFFFFFFF)
val CoolSlateGrid = Color(0xFFEFF4F9)
val LedgerDivider = Color(0xFFE2E8F0)
val HairlineLight = Color(0xFFCBD5E1)
val ObsidianInk = Color(0xFF0D1117)
val GraphiteNote = Color(0xFF475569)

val ElectricCobalt = Color(0xFF2563EB)
val CobaltContainerLight = Color(0xFFDBEAFE)
val OnCobaltContainerLight = Color(0xFF1E3A8A)

val SignalMint = Color(0xFF10B981)
val MintContainerLight = Color(0xFFD1FAE5)
val OnMintContainerLight = Color(0xFF065F46)

val TrialVermilion = Color(0xFFEF4444)
val VermilionContainerLight = Color(0xFFFEE2E2)
val OnVermilionContainerLight = Color(0xFF991B1B)

val AmberWarningLight = Color(0xFFD97706)
val AmberContainerLight = Color(0xFFFEF3C7)

val DeepObsidian = Color(0xFF0B0F17)
val CarbonSheet = Color(0xFF131A26)
val MidnightSlate = Color(0xFF1A2333)
val SlateHairline = Color(0xFF263244)
val CrispChalk = Color(0xFFF1F5F9)
val SteelGray = Color(0xFF94A3B8)

val LuminousCobalt = Color(0xFF60A5FA)
val CobaltContainerDark = Color(0xFF1E3A8A)
val OnCobaltContainerDark = Color(0xFFDBEAFE)

val NeonMint = Color(0xFF34D399)
val MintContainerDark = Color(0xFF064E3B)
val OnMintContainerDark = Color(0xFFA7F3D0)

val CoralVermilion = Color(0xFFF87171)
val VermilionContainerDark = Color(0xFF7F1D1D)
val OnVermilionContainerDark = Color(0xFFFEE2E2)

val AmberWarningDark = Color(0xFFFBBF24)
val AmberContainerDark = Color(0xFF78350F)

val SubRadarLightColorScheme =
    lightColorScheme(
        primary = ElectricCobalt,
        onPrimary = Color.White,
        primaryContainer = CobaltContainerLight,
        onPrimaryContainer = OnCobaltContainerLight,
        secondary = SignalMint,
        onSecondary = Color.White,
        secondaryContainer = MintContainerLight,
        onSecondaryContainer = OnMintContainerLight,
        tertiary = AmberWarningLight,
        onTertiary = Color.White,
        tertiaryContainer = AmberContainerLight,
        onTertiaryContainer = Color(0xFF78350F),
        background = AlabasterPaper,
        onBackground = ObsidianInk,
        surface = AlabasterPaper,
        onSurface = ObsidianInk,
        surfaceVariant = CoolSlateGrid,
        onSurfaceVariant = GraphiteNote,
        surfaceContainerLowest = PureSheet,
        surfaceContainerLow = CoolSlateGrid,
        surfaceContainer = CoolSlateGrid,
        surfaceContainerHigh = LedgerDivider,
        outline = GraphiteNote,
        outlineVariant = HairlineLight,
        error = TrialVermilion,
        onError = Color.White,
        errorContainer = VermilionContainerLight,
        onErrorContainer = OnVermilionContainerLight,
    )

val SubRadarDarkColorScheme =
    darkColorScheme(
        primary = LuminousCobalt,
        onPrimary = Color(0xFF0A192F),
        primaryContainer = CobaltContainerDark,
        onPrimaryContainer = OnCobaltContainerDark,
        secondary = NeonMint,
        onSecondary = Color(0xFF042F2E),
        secondaryContainer = MintContainerDark,
        onSecondaryContainer = OnMintContainerDark,
        tertiary = AmberWarningDark,
        onTertiary = Color(0xFF451A03),
        tertiaryContainer = AmberContainerDark,
        onTertiaryContainer = Color(0xFFFEF3C7),
        background = DeepObsidian,
        onBackground = CrispChalk,
        surface = DeepObsidian,
        onSurface = CrispChalk,
        surfaceVariant = MidnightSlate,
        onSurfaceVariant = SteelGray,
        surfaceContainerLowest = CarbonSheet,
        surfaceContainerLow = CarbonSheet,
        surfaceContainer = MidnightSlate,
        surfaceContainerHigh = SlateHairline,
        outline = SteelGray,
        outlineVariant = SlateHairline,
        error = CoralVermilion,
        onError = Color(0xFF450A0A),
        errorContainer = VermilionContainerDark,
        onErrorContainer = OnVermilionContainerDark,
    )

@Immutable
data class SubRadarAccents(
    val mint: Color,
    val mintContainer: Color,
    val onMintContainer: Color,
    val vermilion: Color,
    val vermilionContainer: Color,
    val onVermilionContainer: Color,
    val amber: Color,
    val amberContainer: Color,
    val onAmberContainer: Color,
    val hairline: Color,
    val elevatedCard: Color,
)

val LightAccents =
    SubRadarAccents(
        mint = SignalMint,
        mintContainer = MintContainerLight,
        onMintContainer = OnMintContainerLight,
        vermilion = TrialVermilion,
        vermilionContainer = VermilionContainerLight,
        onVermilionContainer = OnVermilionContainerLight,
        amber = AmberWarningLight,
        amberContainer = AmberContainerLight,
        onAmberContainer = Color(0xFF92400E),
        hairline = HairlineLight,
        elevatedCard = PureSheet,
    )

val DarkAccents =
    SubRadarAccents(
        mint = NeonMint,
        mintContainer = MintContainerDark,
        onMintContainer = OnMintContainerDark,
        vermilion = CoralVermilion,
        vermilionContainer = VermilionContainerDark,
        onVermilionContainer = OnVermilionContainerDark,
        amber = AmberWarningDark,
        amberContainer = AmberContainerDark,
        onAmberContainer = Color(0xFFFEF3C7),
        hairline = SlateHairline,
        elevatedCard = CarbonSheet,
    )

val LocalSubRadarAccents = staticCompositionLocalOf { LightAccents }
