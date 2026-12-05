package com.scttech.android.kotlin.openfitness.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.WeightUnit
import com.scttech.android.kotlin.openfitness.domain.record.PersonalRecord
import com.scttech.android.kotlin.openfitness.domain.record.RecordKind
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toLocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle


/** "25 reps", "100 kg × 5", or "112.5 kg" for an estimate. */
@Composable
@ReadOnlyComposable
fun PersonalRecord.valueText(unit: WeightUnit): String = when (kind) {
    RecordKind.MOST_REPS -> pluralStringResource(R.plurals.reps_count, reps, reps)
    RecordKind.HEAVIEST_WEIGHT -> stringResource(R.string.weight_times_reps, unit.format(value), reps)
    RecordKind.ESTIMATED_ONE_REP_MAX -> unit.format(value)
}

/** Where an estimate came from, "from 100 kg × 5"; null for records that are a set as lifted. */
@Composable
@ReadOnlyComposable
fun PersonalRecord.basisText(unit: WeightUnit): String? =
    if (kind == RecordKind.ESTIMATED_ONE_REP_MAX && reps > 1) {
        weightKg?.let { stringResource(R.string.record_estimate_basis, unit.format(it), reps) }
    } else {
        null
    }

@Composable
@ReadOnlyComposable
private fun PersonalRecord.dateText(): String =
    achievedAt.toLocalDateTime(TimeZone.currentSystemDefault()).date.toJavaLocalDate()
        .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(currentLocale()))

/** The exercise detail card: each kind of best with when it was set. */
@Composable
fun PersonalRecordsCard(records: List<PersonalRecord>, unit: WeightUnit, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            records.forEach { record ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(record.kind.labelRes), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(record.valueText(unit), style = MaterialTheme.typography.titleMedium)
                        record.basisText(unit)?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Text(record.dateText(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** The session-complete callout for records just broken. Draws nothing when there are none. */
@Composable
fun NewPersonalRecords(records: List<PersonalRecord>, unit: WeightUnit, modifier: Modifier = Modifier) {
    if (records.isEmpty()) return
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.MilitaryTech, contentDescription = null, modifier = Modifier.size(24.dp))
                Text(
                    pluralStringResource(R.plurals.new_personal_records, records.size, records.size),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            val locale = currentLocale()
            records.forEach { record ->
                Text(
                    stringResource(
                        R.string.new_record_line,
                        record.exerciseName,
                        stringResource(record.kind.labelRes).lowercase(locale),
                        record.valueText(unit),
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}
