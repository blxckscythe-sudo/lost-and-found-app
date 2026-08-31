/**
 * Header: Country calling code list plus helpers to combine/split an international phone number.
 * formatInternationalPhoneNumber combines a dial code + local digits into one formatted string; splitInternationalPhoneNumber reverses it for re-editing.
 * Backs PhoneNumberField and every ViewModel that collects a phone number: EmailAuthViewModel, AddItemViewModel, ProfileViewModel, PhoneNumberPromptDialog.
 */

package com.example.lostandfound.util

/** One selectable entry in the country-code dropdown. */
data class CountryCallingCode(val dialCode: String, val countryName: String)

/** Common country calling codes shown in the phone number dropdown, dial-code-first so the
 *  common case (a bare "+44"/"+1"/etc, no country lookup) is easy to scan. Not exhaustive —
 *  covers the app's expected primary markets plus other high-population countries. */
val COUNTRY_CALLING_CODES: List<CountryCallingCode> = listOf(
    CountryCallingCode("+44", "United Kingdom"),
    CountryCallingCode("+1", "United States / Canada"),
    CountryCallingCode("+234", "Nigeria"),
    CountryCallingCode("+91", "India"),
    CountryCallingCode("+61", "Australia"),
    CountryCallingCode("+64", "New Zealand"),
    CountryCallingCode("+27", "South Africa"),
    CountryCallingCode("+254", "Kenya"),
    CountryCallingCode("+233", "Ghana"),
    CountryCallingCode("+353", "Ireland"),
    CountryCallingCode("+49", "Germany"),
    CountryCallingCode("+33", "France"),
    CountryCallingCode("+34", "Spain"),
    CountryCallingCode("+39", "Italy"),
    CountryCallingCode("+31", "Netherlands"),
    CountryCallingCode("+86", "China"),
    CountryCallingCode("+81", "Japan"),
    CountryCallingCode("+82", "South Korea"),
    CountryCallingCode("+92", "Pakistan"),
    CountryCallingCode("+880", "Bangladesh"),
    CountryCallingCode("+63", "Philippines"),
    CountryCallingCode("+65", "Singapore"),
    CountryCallingCode("+971", "United Arab Emirates"),
    CountryCallingCode("+966", "Saudi Arabia"),
    CountryCallingCode("+20", "Egypt"),
    CountryCallingCode("+55", "Brazil"),
    CountryCallingCode("+52", "Mexico")
)

/** Default dropdown selection when no phone number has been entered yet. */
const val DEFAULT_COUNTRY_CALLING_CODE = "+44"

/**
 * Combines a [dialCode] (e.g. "+44") and a [localNumber] (digits only, other characters are
 * stripped) into a single human-readable international number, e.g. "+44 7911 123456". Returns
 * null if [localNumber] has no digits, so callers can treat "not entered" and "cleared" the same
 * way as the pre-split single-field phone number did.
 */
fun formatInternationalPhoneNumber(dialCode: String, localNumber: String): String? {
    val digits = localNumber.filter { it.isDigit() }
    if (digits.isBlank()) return null
    val grouped = if (digits.length > 4) "${digits.take(4)} ${digits.drop(4)}" else digits
    return "$dialCode $grouped"
}

/**
 * Splits a previously-combined international number (e.g. "+44 7911 123456") back into a
 * (dialCode, localDigits) pair for re-editing in the split dropdown + text field UI. Falls back
 * to [DEFAULT_COUNTRY_CALLING_CODE] if [stored] is blank or doesn't start with a known dial code
 * (e.g. a legacy value saved before this split existed).
 */
fun splitInternationalPhoneNumber(stored: String): Pair<String, String> {
    val trimmed = stored.trim()
    if (trimmed.isBlank()) return DEFAULT_COUNTRY_CALLING_CODE to ""
    val match = COUNTRY_CALLING_CODES
        .filter { trimmed.startsWith(it.dialCode) }
        .maxByOrNull { it.dialCode.length }
    val dialCode = match?.dialCode ?: DEFAULT_COUNTRY_CALLING_CODE
    val remainder = if (match != null) trimmed.removePrefix(match.dialCode) else trimmed.removePrefix("+")
    return dialCode to remainder.filter { it.isDigit() }
}
