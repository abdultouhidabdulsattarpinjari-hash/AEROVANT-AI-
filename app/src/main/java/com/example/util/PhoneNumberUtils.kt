package com.example.util

data class CountryDialCode(
    val isoCode: String,
    val name: String,
    val dialCode: String,
    val flagEmoji: String,
    val exampleLocal: String
)

object PhoneNumberUtils {

    val supportedCountries: List<CountryDialCode> = listOf(
        CountryDialCode("IN", "India", "+91", "🇮🇳", "9876543210"),
        CountryDialCode("US", "United States", "+1", "🇺🇸", "4155552671"),
        CountryDialCode("GB", "United Kingdom", "+44", "🇬🇧", "7911123456"),
        CountryDialCode("AE", "United Arab Emirates", "+971", "🇦🇪", "501234567"),
        CountryDialCode("SA", "Saudi Arabia", "+966", "🇸🇦", "501234567"),
        CountryDialCode("PK", "Pakistan", "+92", "🇵🇰", "3001234567"),
        CountryDialCode("BD", "Bangladesh", "+880", "🇧🇩", "1712345678"),
        CountryDialCode("CA", "Canada", "+1", "🇨🇦", "4165550199"),
        CountryDialCode("AU", "Australia", "+61", "🇦🇺", "412345678"),
        CountryDialCode("SG", "Singapore", "+65", "🇸🇬", "81234567"),
        CountryDialCode("DE", "Germany", "+49", "🇩🇪", "15123456789"),
        CountryDialCode("FR", "France", "+33", "🇫🇷", "612345678"),
        CountryDialCode("ID", "Indonesia", "+62", "🇮🇩", "8123456789"),
        CountryDialCode("MY", "Malaysia", "+60", "🇲🇾", "123456789"),
        CountryDialCode("NG", "Nigeria", "+234", "🇳🇬", "8012345678"),
        CountryDialCode("ZA", "South Africa", "+27", "🇿🇦", "711234567")
    )

    private val e164Regex = Regex("^\\+[1-9]\\d{6,14}$")

    /**
     * Converts a raw user phone input + selected country dial code into E.164 format (e.g., "+919876543210").
     * If the user already typed a leading '+', preserves their explicit country prefix.
     */
    fun formatToE164(dialCode: String, rawNumber: String): String {
        val trimmed = rawNumber.trim()
        if (trimmed.isEmpty()) return ""

        if (trimmed.startsWith("+")) {
            val digits = trimmed.drop(1).filter { it.isDigit() }
            return if (digits.isNotEmpty()) "+$digits" else ""
        }

        val normalizedDial = if (dialCode.startsWith("+")) {
            "+" + dialCode.drop(1).filter { it.isDigit() }
        } else {
            "+" + dialCode.filter { it.isDigit() }
        }

        var localDigits = trimmed.filter { it.isDigit() }
        if (localDigits.isEmpty()) return ""

        // Strip trunk prefix '0' if user entered e.g. 09876543210
        while (localDigits.startsWith("0") && localDigits.length > 1) {
            localDigits = localDigits.drop(1)
        }

        return "$normalizedDial$localDigits"
    }

    fun isValidE164(e164Phone: String): Boolean {
        return e164Regex.matches(e164Phone.trim())
    }

    fun filterOtpDigits(raw: String, maxLength: Int = 6): String {
        return raw.filter { it.isDigit() }.take(maxLength)
    }

    fun formatForDisplay(e164Phone: String): String {
        val clean = e164Phone.trim()
        if (!clean.startsWith("+")) return clean
        return when {
            clean.startsWith("+91") && clean.length == 13 ->
                "+91 ${clean.substring(3, 8)} ${clean.substring(8)}"
            clean.startsWith("+1") && clean.length == 12 ->
                "+1 (${clean.substring(2, 5)}) ${clean.substring(5, 8)}-${clean.substring(8)}"
            else -> clean
        }
    }
}
