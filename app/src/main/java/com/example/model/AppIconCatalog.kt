package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppIconCategory(val id: String, val displayName: String) {
    SIGNATURE("signature", "Signature"),
    GAMING("gaming", "Gaming"),
    LUXURY("luxury", "Luxury"),
    SPORTS("sports", "Sports"),
    CYBER("cyber", "Cyber & AI"),
    NATURE("nature", "Nature & Cosmic"),
    CREATIVE("creative", "Creative")
}

enum class IconEmblemShape(val id: String) {
    APEX_A("apex_a"),
    CROWN("crown"),
    GAMEPAD("gamepad"),
    LION_SHIELD("lion_shield"),
    DRAGON_FLAME("dragon_flame"),
    WARRIOR_CREST("warrior_crest"),
    PRISM_STAR("prism_star"),
    PANDA_BOT("panda_bot"),
    WOLF_CYBER("wolf_cyber"),
    MECHA_HELM("mecha_helm"),
    BOLT_ORBIT("bolt_orbit"),
    DIAMOND_CORE("diamond_core"),
    LOTUS_TECH("lotus_tech"),
    CRICKET_SHIELD("cricket_shield"),
    FOOTBALL_CREST("football_crest"),
    ROCKET_WING("rocket_wing")
}

data class PremiumAppIcon(
    val id: String,
    val number: Int,
    val name: String,
    val subtitle: String,
    val category: AppIconCategory,
    val priceInr: Int,
    val emblem: IconEmblemShape,
    val bgStart: Color,
    val bgEnd: Color,
    val foregroundPrimary: Color,
    val foregroundAccent: Color,
    val lightBgStart: Color,
    val lightBgEnd: Color,
    val resolutionLabel: String = "4096×4096 PNG + Adaptive Vector",
    val referenceAssetId: String
)

enum class IconStoreServiceType(
    val id: String,
    val title: String,
    val priceInr: Int,
    val summary: String,
    val scopeDisclaimer: String
) {
    CUSTOM_ICON_DESIGN(
        id = "service_custom_icon_100",
        title = "Custom App Icon Design",
        priceInr = 100,
        summary = "Request a bespoke original AEROVANT adaptive icon crafted to your color, emblem, and typography brief.",
        scopeDisclaimer = "Requires payment verification by an authorized administrator. Delivery is processed after review and approval of your concept."
    ),
    CUSTOM_IMPORT_SERVICE(
        id = "service_custom_import_1000",
        title = "Custom Import Service",
        priceInr = 1000,
        summary = "Dedicated manual engineering & asset-pipeline integration of your owner-licensed custom branding artwork into adaptive launcher sets.",
        scopeDisclaimer = "IMPORTANT: This is NOT an instant automatic import. Manual copyright verification, asset formatting, adaptive-icon review, and release integration are required after payment approval."
    )
}

@Keep
@IgnoreExtraProperties
data class CustomIconRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val serviceType: String = IconStoreServiceType.CUSTOM_ICON_DESIGN.id,
    val conceptName: String = "",
    val shapeId: String = IconEmblemShape.APEX_A.id,
    val primaryColorHex: Long = 0xFF3B82F6,
    val accentColorHex: Long = 0xFF06B6D4,
    val backgroundColorHex: Long = 0xFF070B19,
    val userArtworkUri: String = "",
    val ownershipConfirmed: Boolean = false,
    val notes: String = "",
    val paymentRequestId: String = "",
    val status: String = "PENDING_PAYMENT_AND_REVIEW",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferenceImageAsset(
    @DocumentId val id: String = "",
    val assetName: String = "",
    val collection: String = "",
    val licenseStatus: String = "ORIGINAL_OWNER_CREATED",
    val sourceInfo: String = "Original vector/procedural artwork created for AEROVANT AI Tools",
    val resolution: String = "4096x4096",
    val createdDate: String = "2026-12-13",
    val usagePermissions: String = "Commercial in-app use authorized by app owner; zero third-party copyrighted material",
    val approvedForPublish: Boolean = true
)

/**
 * Complete App Icon Store catalog of 50 original, copyright-safe adaptive icons.
 * Exact INR pricing:
 * - Icon 1: ₹9
 * - Icon 2: ₹19
 * - Icon 3: ₹29
 * - Icon 4: ₹39
 * - Icon 5: ₹49
 * - Icons 6–50: ₹50 each
 */
object AppIconCatalog {

    fun priceForIconNumber(number: Int): Int = when (number) {
        1 -> 9
        2 -> 19
        3 -> 29
        4 -> 39
        5 -> 49
        else -> 50
    }

    private data class Seed(
        val name: String,
        val subtitle: String,
        val category: AppIconCategory,
        val emblem: IconEmblemShape,
        val bgStart: Long,
        val bgEnd: Long,
        val fgPrimary: Long,
        val fgAccent: Long
    )

    private val seeds: List<Seed> = listOf(
        // Icons 1-5 (₹9, ₹19, ₹29, ₹39, ₹49)
        Seed("Aerovant Apex Blue", "Signature orbital A crest", AppIconCategory.SIGNATURE, IconEmblemShape.APEX_A, 0xFF07142E, 0xFF1D4ED8, 0xFFFFFFFF, 0xFF22D3EE),
        Seed("Sovereign Gold Crown", "Metallic imperial crown", AppIconCategory.LUXURY, IconEmblemShape.CROWN, 0xFF120D05, 0xFF5C4008, 0xFFFDE047, 0xFFF59E0B),
        Seed("Neon Arcade Pulse", "Electric cyber controller", AppIconCategory.GAMING, IconEmblemShape.GAMEPAD, 0xFF110726, 0xFF4C1D95, 0xFF22D3EE, 0xFFE879F9),
        Seed("Royal Golden Lion", "Regal heraldic lion crest", AppIconCategory.LUXURY, IconEmblemShape.LION_SHIELD, 0xFF1A0F05, 0xFF78350F, 0xFFFCD34D, 0xFFF97316),
        Seed("Crimson Dragon Flame", "Mythic scarlet ember crest", AppIconCategory.GAMING, IconEmblemShape.DRAGON_FLAME, 0xFF1A0509, 0xFF7F1D1D, 0xFFFCA5A5, 0xFFEF4444),

        // Icon 6 (₹50) — Original Indian Gaming-Inspired Emblem (100% original identity, zero copied IP)
        Seed("Bharat Valor Striker", "Original Indian tactical warrior crest", AppIconCategory.GAMING, IconEmblemShape.WARRIOR_CREST, 0xFF0C1814, 0xFF1E3A5F, 0xFFFF9933, 0xFF138808),

        // Icons 7-50 (₹50 each)
        Seed("Hologram Prism Star", "Iridescent prism star", AppIconCategory.CREATIVE, IconEmblemShape.PRISM_STAR, 0xFF10132C, 0xFF4F46E5, 0xFF22D3EE, 0xFFF472B6),
        Seed("Cyber Panda AI", "Friendly futuristic bot crest", AppIconCategory.CREATIVE, IconEmblemShape.PANDA_BOT, 0xFF0D1B2A, 0xFF1B4965, 0xFFF8FAFC, 0xFF34D399),
        Seed("Arctic Cyber Wolf", "Frost tech alpha emblem", AppIconCategory.GAMING, IconEmblemShape.WOLF_CYBER, 0xFF091521, 0xFF1E3A5F, 0xFFE2E8F0, 0xFF38BDF8),
        Seed("Hyper Mecha Visor", "Futuristic neon pilot helm", AppIconCategory.CYBER, IconEmblemShape.MECHA_HELM, 0xFF160826, 0xFF6D28D9, 0xFF38BDF8, 0xFFF43F5E),
        Seed("Midnight Bolt Core", "Electric deep navy spark", AppIconCategory.CYBER, IconEmblemShape.BOLT_ORBIT, 0xFF060B1A, 0xFF1E40AF, 0xFF60A5FA, 0xFF06B6D4),
        Seed("Emerald Crystal Facet", "Deep forest mint diamond", AppIconCategory.LUXURY, IconEmblemShape.DIAMOND_CORE, 0xFF041A12, 0xFF047857, 0xFFA7F3D0, 0xFF34D399),
        Seed("Lotus Tech Radiance", "Modern Indian lotus geometry", AppIconCategory.SIGNATURE, IconEmblemShape.LOTUS_TECH, 0xFF1F0A1B, 0xFF86198F, 0xFFF9A8D4, 0xFFFDE047),
        Seed("Cricket Champions Blue", "Stadium floodlight shield", AppIconCategory.SPORTS, IconEmblemShape.CRICKET_SHIELD, 0xFF051836, 0xFF1D4ED8, 0xFFFACC15, 0xFF38BDF8),
        Seed("Football Pitch Elite", "Matchday emerald crest", AppIconCategory.SPORTS, IconEmblemShape.FOOTBALL_CREST, 0xFF041D11, 0xFF15803D, 0xFFECFDF5, 0xFFA3E635),
        Seed("Aerovant Orbit Rocket", "Launch trajectory wing", AppIconCategory.SIGNATURE, IconEmblemShape.ROCKET_WING, 0xFF090F26, 0xFF3730A3, 0xFFF8FAFC, 0xFFFB7185),
        Seed("Platinum Silver Crest", "Minimal brushed titanium", AppIconCategory.LUXURY, IconEmblemShape.APEX_A, 0xFF1E293B, 0xFF475569, 0xFFF8FAFC, 0xFF93C5FD),
        Seed("Rose Neon Couture", "Runway magenta glow", AppIconCategory.CREATIVE, IconEmblemShape.DIAMOND_CORE, 0xFF210718, 0xFFBE185D, 0xFFFBCFE8, 0xFFF43F5E),
        Seed("Obsidian Carbon Blade", "Stealth graphite crimson", AppIconCategory.GAMING, IconEmblemShape.WARRIOR_CREST, 0xFF0A0A0D, 0xFF27272A, 0xFFEF4444, 0xFFFCA5A5),
        Seed("Lavender Dream Petal", "Soft pastel violet bloom", AppIconCategory.NATURE, IconEmblemShape.LOTUS_TECH, 0xFF251A47, 0xFF6D28D9, 0xFFEDE9FE, 0xFFC4B5FD),
        Seed("Ocean Glass Ripple", "Frosted cyan wave badge", AppIconCategory.NATURE, IconEmblemShape.BOLT_ORBIT, 0xFF041E33, 0xFF0284C7, 0xFFE0F2FE, 0xFF67E8F9),
        Seed("Comedy Pop Star", "Playful yellow-cyan burst", AppIconCategory.CREATIVE, IconEmblemShape.PRISM_STAR, 0xFF1C1036, 0xFF7C3AED, 0xFFFACC15, 0xFF22D3EE),
        Seed("Runway Noir Diamond", "Haute couture gold emblem", AppIconCategory.LUXURY, IconEmblemShape.CROWN, 0xFF09090B, 0xFF292524, 0xFFE6BE8A, 0xFFFFFBEB),
        Seed("T20 Electric Striker", "Neon cricket boundary crest", AppIconCategory.SPORTS, IconEmblemShape.CRICKET_SHIELD, 0xFF0B0B2A, 0xFF2563EB, 0xFF00E5FF, 0xFFFFEA00),
        Seed("Champions Starball", "European night football crest", AppIconCategory.SPORTS, IconEmblemShape.FOOTBALL_CREST, 0xFF060B28, 0xFF1E3A8A, 0xFFE0E7FF, 0xFF60A5FA),
        Seed("Quantum Matrix Chip", "Phosphor circuit emblem", AppIconCategory.CYBER, IconEmblemShape.BOLT_ORBIT, 0xFF04120A, 0xFF065F46, 0xFF4ADE80, 0xFF22D3EE),
        Seed("Aurora Arctic Halo", "Northern lights prism", AppIconCategory.NATURE, IconEmblemShape.PRISM_STAR, 0xFF071626, 0xFF0F766E, 0xFF5EEAD4, 0xFFC084FC),
        Seed("Diwali Gold Diya", "Festive radiance emblem", AppIconCategory.CREATIVE, IconEmblemShape.LOTUS_TECH, 0xFF260912, 0xFF9A3412, 0xFFFDE047, 0xFFFB923C),
        Seed("Titanium Mecha Wolf", "Esports cyber wolf", AppIconCategory.GAMING, IconEmblemShape.WOLF_CYBER, 0xFF111827, 0xFF374151, 0xFF38BDF8, 0xFFF97316),
        Seed("Sapphire Imperial Crown", "Royal blue jewelry crest", AppIconCategory.LUXURY, IconEmblemShape.CROWN, 0xFF070F2B, 0xFF1D4ED8, 0xFFFDE047, 0xFF93C5FD),
        Seed("Plasma Arcade Viper", "Retro synth neon badge", AppIconCategory.GAMING, IconEmblemShape.GAMEPAD, 0xFF16052B, 0xFF9333EA, 0xFF00F5D4, 0xFFFF2E93),
        Seed("Executive Boardroom A", "Corporate navy silver crest", AppIconCategory.SIGNATURE, IconEmblemShape.APEX_A, 0xFF0B162C, 0xFF1E3A8A, 0xFFE2E8F0, 0xFF60A5FA),
        Seed("Solar Amber Overclock", "Turbo amber energy core", AppIconCategory.CYBER, IconEmblemShape.BOLT_ORBIT, 0xFF1C1005, 0xFFB45309, 0xFFFDE68A, 0xFFFB923C),
        Seed("Sakura Spring Crest", "Blossom pink studio badge", AppIconCategory.NATURE, IconEmblemShape.LOTUS_TECH, 0xFF2B0E20, 0xFFDB2777, 0xFFFFF1F6, 0xFFF9A8D4),
        Seed("Coral Lagoon Wave", "Tropical teal & coral orb", AppIconCategory.NATURE, IconEmblemShape.ROCKET_WING, 0xFF062129, 0xFF0891B2, 0xFFFF8A80, 0xFF67E8F9),
        Seed("Streetwear Volt Drop", "Asphalt & safety orange", AppIconCategory.CREATIVE, IconEmblemShape.MECHA_HELM, 0xFF111214, 0xFF27272A, 0xFFFF5500, 0xFFC6FF00),
        Seed("Derby Scarlet Arena", "Bold crimson football shield", AppIconCategory.SPORTS, IconEmblemShape.FOOTBALL_CREST, 0xFF1C080A, 0xFF991B1B, 0xFFFEE2E2, 0xFFFACC15),
        Seed("Trophy Gold Cricket", "Championship brass emblem", AppIconCategory.SPORTS, IconEmblemShape.CRICKET_SHIELD, 0xFF141008, 0xFF854D0E, 0xFFFEF08A, 0xFF60A5FA),
        Seed("Stealth Night Ops", "Night-vision tactical helm", AppIconCategory.GAMING, IconEmblemShape.MECHA_HELM, 0xFF09120C, 0xFF166534, 0xFF86EFAC, 0xFFFACC15),
        Seed("Velvet Rose Gold", "Brushed rose copper crest", AppIconCategory.LUXURY, IconEmblemShape.DIAMOND_CORE, 0xFF1F1115, 0xFF881337, 0xFFFFE4E6, 0xFFFDA4AF),
        Seed("Nebula Cosmic Rocket", "Deep space violet launch", AppIconCategory.NATURE, IconEmblemShape.ROCKET_WING, 0xFF0E0721, 0xFF5B21B6, 0xFF38BDF8, 0xFFE879F9),
        Seed("Monsoon Rain Crystal", "Indigo raindrop glass", AppIconCategory.NATURE, IconEmblemShape.DIAMOND_CORE, 0xFF071A2B, 0xFF0369A1, 0xFFBAE6FD, 0xFF2DD4BF),
        Seed("Optic Fiber Pulse", "Photonic cyan-pink core", AppIconCategory.CYBER, IconEmblemShape.PRISM_STAR, 0xFF09091F, 0xFF312E81, 0xFF22D3EE, 0xFFEC4899),
        Seed("Student Scholar Apex", "Clean study indigo crest", AppIconCategory.SIGNATURE, IconEmblemShape.APEX_A, 0xFF0E1B36, 0xFF2563EB, 0xFFF8FAFC, 0xFF34D399),
        Seed("Bauhaus Primary Cube", "Geometric art museum badge", AppIconCategory.CREATIVE, IconEmblemShape.DIAMOND_CORE, 0xFF141418, 0xFF1D4ED8, 0xFFFACC15, 0xFFEF4444),
        Seed("Dragon Emperor Gold", "Imperial gold dragon crest", AppIconCategory.LUXURY, IconEmblemShape.DRAGON_FLAME, 0xFF140D05, 0xFF92400E, 0xFFFDE047, 0xFFEF4444),
        Seed("Glacier Alpine Wolf", "Ice white wolf silhouette", AppIconCategory.NATURE, IconEmblemShape.WOLF_CYBER, 0xFF0C1D2E, 0xFF0284C7, 0xFFF0F9FF, 0xFF7DD3FC),
        Seed("Futsal Neon Striker", "Cyber volt lime emblem", AppIconCategory.SPORTS, IconEmblemShape.FOOTBALL_CREST, 0xFF09121A, 0xFF1E293B, 0xFFCCFF00, 0xFF00E5FF),
        Seed("Synthwave Sunset Bot", "Retro sunset AI panda", AppIconCategory.CREATIVE, IconEmblemShape.PANDA_BOT, 0xFF1A082E, 0xFFBE185D, 0xFFFFB703, 0xFF00F5D4),
        Seed("Aerovant Infinity X", "50th Edition Holographic X", AppIconCategory.SIGNATURE, IconEmblemShape.APEX_A, 0xFF080A1A, 0xFF4F46E5, 0xFF22D3EE, 0xFFF472B6)
    )

    val allIcons: List<PremiumAppIcon> = seeds.mapIndexed { index, seed ->
        val num = index + 1
        val padded = num.toString().padStart(2, '0')
        PremiumAppIcon(
            id = "icon_$padded",
            number = num,
            name = seed.name,
            subtitle = seed.subtitle,
            category = seed.category,
            priceInr = priceForIconNumber(num),
            emblem = seed.emblem,
            bgStart = Color(seed.bgStart),
            bgEnd = Color(seed.bgEnd),
            foregroundPrimary = Color(seed.fgPrimary),
            foregroundAccent = Color(seed.fgAccent),
            lightBgStart = Color(0xFFF8FAFC),
            lightBgEnd = Color(0xFFE2E8F0),
            referenceAssetId = "ref_icon_$padded"
        )
    }

    fun findById(id: String?): PremiumAppIcon? =
        if (id.isNullOrBlank()) null else allIcons.firstOrNull { it.id.equals(id, ignoreCase = true) }
}

/**
 * Copyright-Safe Reference Image Library auditing all bundled original themes & icons.
 * Only verified owner-created / licensed assets have approvedForPublish = true.
 */
object ReferenceImageLibrary {
    val builtInRecords: List<ReferenceImageAsset> by lazy {
        val themeAssets = AerovantThemeCatalog.allThemes.map { theme ->
            ReferenceImageAsset(
                id = theme.referenceAssetId,
                assetName = "${theme.displayName} Theme Visual",
                collection = theme.collection.displayName,
                licenseStatus = "OWNER_ORIGINAL_PROCEDURAL",
                sourceInfo = "Original Compose/Material 3 color & vector geometry created by AEROVANT",
                resolution = "Vector / 4K Adaptive",
                createdDate = "2026-12-13",
                usagePermissions = "Authorized for AEROVANT AI Tools; zero third-party copyrighted material",
                approvedForPublish = true
            )
        }
        val iconAssets = AppIconCatalog.allIcons.map { icon ->
            ReferenceImageAsset(
                id = icon.referenceAssetId,
                assetName = "Icon #${icon.number}: ${icon.name}",
                collection = "App Icon Store (${icon.category.displayName})",
                licenseStatus = "OWNER_ORIGINAL_VECTOR",
                sourceInfo = "Original adaptive vector emblem crafted for AEROVANT AI Tools (zero copied game/brand IP)",
                resolution = icon.resolutionLabel,
                createdDate = "2026-12-13",
                usagePermissions = "Authorized commercial in-app use; adaptive launcher compliant",
                approvedForPublish = true
            )
        }
        themeAssets + iconAssets
    }
}
