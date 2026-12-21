package com.joecode.fragrancevault.ui.submit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.joecode.fragrancevault.data.Fragrance
import com.joecode.fragrancevault.data.NotePyramid
import com.joecode.fragrancevault.ui.components.ChoiceChipRow
import java.util.Calendar

val GENDERS = listOf("Male", "Female", "Unisex")
val CONCENTRATIONS = listOf("EDT", "EDP", "Parfum", "Extrait", "EDC", "Cologne")
val LONGEVITY_OPTIONS = listOf("Poor", "Moderate", "Good", "Long lasting", "Eternal")
val SILLAGE_OPTIONS = listOf("Intimate", "Soft", "Moderate", "Strong", "Enormous")

/** Editable fields shared by the submission form and the admin review screen. */
class FragranceFormState(initial: Fragrance = Fragrance()) {
    var name by mutableStateOf(initial.name)
    var brand by mutableStateOf(initial.brand)
    var year by mutableStateOf(initial.year.orEmpty())
    var perfumers by mutableStateOf(initial.perfumers.orEmpty())
    var country by mutableStateOf(initial.country.orEmpty())
    var price by mutableStateOf(initial.price?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() }.orEmpty())
    var imageUrl by mutableStateOf(initial.imageUrl.orEmpty())
    var gender by mutableStateOf(GENDERS.firstOrNull { it.equals(initial.gender, true) })
    var concentration by mutableStateOf(CONCENTRATIONS.firstOrNull { it.equals(initial.oilType, true) } ?: initial.oilType)
    var longevity by mutableStateOf(LONGEVITY_OPTIONS.firstOrNull { it.equals(initial.longevity, true) } ?: initial.longevity)
    var sillage by mutableStateOf(SILLAGE_OPTIONS.firstOrNull { it.equals(initial.sillage, true) } ?: initial.sillage)
    var topNotes by mutableStateOf(initial.notes.top.joinToString(", "))
    var heartNotes by mutableStateOf(initial.notes.middle.joinToString(", "))
    var baseNotes by mutableStateOf(initial.notes.base.joinToString(", "))
    var accords by mutableStateOf(initial.mainAccords.joinToString(", "))
    private val seasonRanking = initial.seasonRanking
    private val blindBuyScore = initial.blindBuyScore

    /** Errors are only shown after the first save attempt. */
    var showErrors by mutableStateOf(false)

    fun errors(): Map<String, String> = buildMap {
        if (name.trim().count { it.isLetterOrDigit() } < 2) put("name", "Enter the fragrance name.")
        if (brand.trim().count { it.isLetter() } < 2) put("brand", "Enter the house or brand.")
        if (gender == null) put("gender", "Pick who it's marketed to.")
        if (concentration.isNullOrBlank()) put("concentration", "Pick a concentration.")
        if (splitList(accords).isEmpty()) put("accords", "Add at least one accord, such as woody or citrus.")
        if (splitList(topNotes + "," + heartNotes + "," + baseNotes).any { note -> note.none { it.isLetter() } }) {
            put("notes", "Notes should be words, such as Bergamot or Musk.")
        }
        year.trim().takeIf { it.isNotEmpty() }?.let {
            val y = it.toIntOrNull()
            val max = Calendar.getInstance().get(Calendar.YEAR) + 1
            if (y == null || y !in 1700..max) put("year", "Enter a year between 1700 and $max.")
        }
        price.trim().takeIf { it.isNotEmpty() }?.let {
            val p = it.removePrefix("$").toDoubleOrNull()
            if (p == null || p < 0 || p > 100_000) put("price", "Enter a price as a number, such as 120.")
        }
    }

    fun toFragrance(id: String = ""): Fragrance = Fragrance(
        id = id,
        name = name.trim(),
        brand = brand.trim(),
        imageUrl = imageUrl.trim().ifEmpty { null },
        gender = gender,
        oilType = concentration?.trim()?.ifEmpty { null },
        longevity = longevity,
        sillage = sillage,
        price = price.trim().removePrefix("$").toDoubleOrNull(),
        year = year.trim().ifEmpty { null },
        country = country.trim().ifEmpty { null },
        perfumers = perfumers.trim().ifEmpty { null },
        mainAccords = splitList(accords).map { it.lowercase() },
        notes = NotePyramid(splitList(topNotes), splitList(heartNotes), splitList(baseNotes)),
        seasonRanking = seasonRanking,
        blindBuyScore = blindBuyScore,
    )

    private fun splitList(raw: String) = raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

@Composable
fun FragranceForm(state: FragranceFormState, showImageUrl: Boolean = false) {
    val errors = if (state.showErrors) state.errors() else emptyMap()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Field("Name", state.name, { state.name = it }, errors["name"], required = true)
        Field("House or brand", state.brand, { state.brand = it }, errors["brand"], required = true)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Field("Year", state.year, { state.year = it }, errors["year"], Modifier.weight(1f), KeyboardType.Number)
            Field("Price (USD)", state.price, { state.price = it }, errors["price"], Modifier.weight(1f), KeyboardType.Decimal)
        }
        Field("Perfumer", state.perfumers, { state.perfumers = it }, null)
        Field("Country of origin", state.country, { state.country = it }, null)
        if (showImageUrl) Field("Image URL", state.imageUrl, { state.imageUrl = it }, null, keyboard = KeyboardType.Uri)

        Choice("Gender *", GENDERS, state.gender, { state.gender = it }, errors["gender"])
        Choice("Concentration *", CONCENTRATIONS, state.concentration, { state.concentration = it }, errors["concentration"])
        Choice("Longevity", LONGEVITY_OPTIONS, state.longevity, { state.longevity = if (state.longevity == it) null else it }, null)
        Choice("Sillage", SILLAGE_OPTIONS, state.sillage, { state.sillage = if (state.sillage == it) null else it }, null)

        Text("Separate notes and accords with commas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Field("Top notes", state.topNotes, { state.topNotes = it }, errors["notes"])
        Field("Heart notes", state.heartNotes, { state.heartNotes = it }, null)
        Field("Base notes", state.baseNotes, { state.baseNotes = it }, null)
        Field("Main accords", state.accords, { state.accords = it }, errors["accords"], required = true)
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    error: String?,
    modifier: Modifier = Modifier.fillMaxWidth(),
    keyboard: KeyboardType = KeyboardType.Text,
    required: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(if (required) "$label *" else label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = keyboard != KeyboardType.Text,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, capitalization = KeyboardCapitalization.Words),
        modifier = modifier,
    )
}

@Composable
private fun Choice(label: String, options: List<String>, selected: String?, onSelect: (String) -> Unit, error: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        ChoiceChipRow(options.map { it to it }, selected ?: "", onSelect, Modifier.padding(start = 0.dp))
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    }
}
