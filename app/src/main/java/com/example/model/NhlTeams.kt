package com.example.model

data class TeamBadgePalette(
    val primaryHex: Long,
    val secondaryHex: Long,
    val textHex: Long,
    val accentHex: Long
)

data class NhlTeamOption(
    val abbrev: String,
    val fullName: String,
    val commonName: String,
    val division: String,
    val accentHex: Long,
    val primaryHex: Long,
    val secondaryHex: Long,
    val textHex: Long
) {
    val badgePalette: TeamBadgePalette
        get() = TeamBadgePalette(
            primaryHex = primaryHex,
            secondaryHex = secondaryHex,
            textHex = textHex,
            accentHex = accentHex
        )
}

object NhlTeams {
    private val defaultPalette = TeamBadgePalette(
        primaryHex = 0xFF1E293B,
        secondaryHex = 0xFF64748B,
        textHex = 0xFFFFFFFF,
        accentHex = 0xFF38BDF8
    )

    val all: List<NhlTeamOption> = listOf(
        NhlTeamOption(
            abbrev = "ANA",
            fullName = "Anaheim Ducks",
            commonName = "Ducks",
            division = "Pacific",
            accentHex = 0xFFF47A38,
            primaryHex = 0xFFF47A38,
            secondaryHex = 0xFFC69214,
            textHex = 0xFF0A0B0D
        ),
        NhlTeamOption(
            abbrev = "BOS",
            fullName = "Boston Bruins",
            commonName = "Bruins",
            division = "Atlantic",
            accentHex = 0xFFFFB81C,
            primaryHex = 0xFF141414,
            secondaryHex = 0xFFFFB81C,
            textHex = 0xFFFFB81C
        ),
        NhlTeamOption(
            abbrev = "BUF",
            fullName = "Buffalo Sabres",
            commonName = "Sabres",
            division = "Atlantic",
            accentHex = 0xFF3B82F6,
            primaryHex = 0xFF003087,
            secondaryHex = 0xFFFFB81C,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "CGY",
            fullName = "Calgary Flames",
            commonName = "Flames",
            division = "Pacific",
            accentHex = 0xFFE11D48,
            primaryHex = 0xFFC8102E,
            secondaryHex = 0xFFF1BE48,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "CAR",
            fullName = "Carolina Hurricanes",
            commonName = "Hurricanes",
            division = "Metropolitan",
            accentHex = 0xFFEF4444,
            primaryHex = 0xFFCE1126,
            secondaryHex = 0xFFA2AAAD,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "CHI",
            fullName = "Chicago Blackhawks",
            commonName = "Blackhawks",
            division = "Central",
            accentHex = 0xFFDC2626,
            primaryHex = 0xFFCF0A2C,
            secondaryHex = 0xFFFFFFFF,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "COL",
            fullName = "Colorado Avalanche",
            commonName = "Avalanche",
            division = "Central",
            accentHex = 0xFF38BDF8,
            primaryHex = 0xFF6F263D,
            secondaryHex = 0xFF3895D3,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "CBJ",
            fullName = "Columbus Blue Jackets",
            commonName = "Blue Jackets",
            division = "Metropolitan",
            accentHex = 0xFF60A5FA,
            primaryHex = 0xFF002654,
            secondaryHex = 0xFFCE1126,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "DAL",
            fullName = "Dallas Stars",
            commonName = "Stars",
            division = "Central",
            accentHex = 0xFF10B981,
            primaryHex = 0xFF006847,
            secondaryHex = 0xFFD1D5DB,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "DET",
            fullName = "Detroit Red Wings",
            commonName = "Red Wings",
            division = "Atlantic",
            accentHex = 0xFFEF4444,
            primaryHex = 0xFFCE1126,
            secondaryHex = 0xFFFFFFFF,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "EDM",
            fullName = "Edmonton Oilers",
            commonName = "Oilers",
            division = "Pacific",
            accentHex = 0xFFF97316,
            primaryHex = 0xFF041E42,
            secondaryHex = 0xFFFF4C00,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "FLA",
            fullName = "Florida Panthers",
            commonName = "Panthers",
            division = "Atlantic",
            accentHex = 0xFFF43F5E,
            primaryHex = 0xFFC8102E,
            secondaryHex = 0xFFB9975B,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "LAK",
            fullName = "Los Angeles Kings",
            commonName = "Kings",
            division = "Pacific",
            accentHex = 0xFFCBD5E1,
            primaryHex = 0xFF18191C,
            secondaryHex = 0xFFA2AAAD,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "MIN",
            fullName = "Minnesota Wild",
            commonName = "Wild",
            division = "Central",
            accentHex = 0xFF22C55E,
            primaryHex = 0xFF154734,
            secondaryHex = 0xFFDDA032,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "MTL",
            fullName = "Montreal Canadiens",
            commonName = "Canadiens",
            division = "Atlantic",
            accentHex = 0xFFEF4444,
            primaryHex = 0xFFAF1E2D,
            secondaryHex = 0xFF2563EB,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "NSH",
            fullName = "Nashville Predators",
            commonName = "Predators",
            division = "Central",
            accentHex = 0xFFFACC15,
            primaryHex = 0xFFFFB81C,
            secondaryHex = 0xFF041E42,
            textHex = 0xFF041E42
        ),
        NhlTeamOption(
            abbrev = "NJD",
            fullName = "New Jersey Devils",
            commonName = "Devils",
            division = "Metropolitan",
            accentHex = 0xFFEF4444,
            primaryHex = 0xFFCE1126,
            secondaryHex = 0xFF18181B,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "NYI",
            fullName = "New York Islanders",
            commonName = "Islanders",
            division = "Metropolitan",
            accentHex = 0xFF38BDF8,
            primaryHex = 0xFF00539B,
            secondaryHex = 0xFFF47D30,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "NYR",
            fullName = "New York Rangers",
            commonName = "Rangers",
            division = "Metropolitan",
            accentHex = 0xFF3B82F6,
            primaryHex = 0xFF0038A8,
            secondaryHex = 0xFFCE1126,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "OTT",
            fullName = "Ottawa Senators",
            commonName = "Senators",
            division = "Atlantic",
            accentHex = 0xFFE11D48,
            primaryHex = 0xFFC52032,
            secondaryHex = 0xFFC2912C,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "PHI",
            fullName = "Philadelphia Flyers",
            commonName = "Flyers",
            division = "Metropolitan",
            accentHex = 0xFFF97316,
            primaryHex = 0xFFF74902,
            secondaryHex = 0xFF141414,
            textHex = 0xFF0A0B0D
        ),
        NhlTeamOption(
            abbrev = "PIT",
            fullName = "Pittsburgh Penguins",
            commonName = "Penguins",
            division = "Metropolitan",
            accentHex = 0xFFFBBF24,
            primaryHex = 0xFF141414,
            secondaryHex = 0xFFFCB514,
            textHex = 0xFFFCB514
        ),
        NhlTeamOption(
            abbrev = "SJS",
            fullName = "San Jose Sharks",
            commonName = "Sharks",
            division = "Pacific",
            accentHex = 0xFF14B8A6,
            primaryHex = 0xFF006D75,
            secondaryHex = 0xFFEA7200,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "SEA",
            fullName = "Seattle Kraken",
            commonName = "Kraken",
            division = "Pacific",
            accentHex = 0xFF67E8F9,
            primaryHex = 0xFF001628,
            secondaryHex = 0xFF99D9D9,
            textHex = 0xFF99D9D9
        ),
        NhlTeamOption(
            abbrev = "STL",
            fullName = "St. Louis Blues",
            commonName = "Blues",
            division = "Central",
            accentHex = 0xFF3B82F6,
            primaryHex = 0xFF002F87,
            secondaryHex = 0xFFFCB514,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "TBL",
            fullName = "Tampa Bay Lightning",
            commonName = "Lightning",
            division = "Atlantic",
            accentHex = 0xFF60A5FA,
            primaryHex = 0xFF002868,
            secondaryHex = 0xFFE5E7EB,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "TOR",
            fullName = "Toronto Maple Leafs",
            commonName = "Maple Leafs",
            division = "Atlantic",
            accentHex = 0xFF38BDF8,
            primaryHex = 0xFF00205B,
            secondaryHex = 0xFFFFFFFF,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "UTA",
            fullName = "Utah Mammoth",
            commonName = "Mammoth",
            division = "Central",
            accentHex = 0xFF7DD3FC,
            primaryHex = 0xFF0E1116,
            secondaryHex = 0xFF69B3E7,
            textHex = 0xFF69B3E7
        ),
        NhlTeamOption(
            abbrev = "VAN",
            fullName = "Vancouver Canucks",
            commonName = "Canucks",
            division = "Pacific",
            accentHex = 0xFF22C55E,
            primaryHex = 0xFF00205B,
            secondaryHex = 0xFF00843D,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "VGK",
            fullName = "Vegas Golden Knights",
            commonName = "Golden Knights",
            division = "Pacific",
            accentHex = 0xFFD4AF37,
            primaryHex = 0xFF333F42,
            secondaryHex = 0xFFB4975A,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "WSH",
            fullName = "Washington Capitals",
            commonName = "Capitals",
            division = "Metropolitan",
            accentHex = 0xFFEF4444,
            primaryHex = 0xFFC8102E,
            secondaryHex = 0xFF1E3A8A,
            textHex = 0xFFFFFFFF
        ),
        NhlTeamOption(
            abbrev = "WPG",
            fullName = "Winnipeg Jets",
            commonName = "Jets",
            division = "Central",
            accentHex = 0xFF60A5FA,
            primaryHex = 0xFF041E42,
            secondaryHex = 0xFF5596E6,
            textHex = 0xFFFFFFFF
        )
    )

    private val byAbbrev: Map<String, NhlTeamOption> = all.associateBy { it.abbrev }

    fun findByAbbrev(abbrev: String): NhlTeamOption {
        return byAbbrev[abbrev.uppercase()] ?: byAbbrev.getValue("OTT")
    }

    fun accentHexFor(abbrev: String): Long {
        return byAbbrev[abbrev.uppercase()]?.accentHex ?: defaultPalette.accentHex
    }

    fun paletteFor(abbrev: String): TeamBadgePalette {
        return byAbbrev[abbrev.uppercase()]?.badgePalette ?: defaultPalette
    }
}
