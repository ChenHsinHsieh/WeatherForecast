package com.interview.weatherforecast.feature.detail.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.interview.weatherforecast.core.domain.model.WeatherCondition
import com.interview.weatherforecast.core.ui.component.WeatherIcon
import com.interview.weatherforecast.core.ui.provider.WeatherDrawableProviderImpl
import com.interview.weatherforecast.core.ui.theme.Dimen
import com.interview.weatherforecast.core.ui.theme.WeatherTheme
import com.interview.weatherforecast.feature.detail.DayRowUi

private val DayIconSize = 32.dp

/** The weekday takes the slack so that the icon and both temperatures line up down the column. */
@Composable
internal fun DayRow(modifier: Modifier = Modifier, day: DayRowUi) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Dimen.spaceS),
        horizontalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = day.label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        WeatherIcon(iconRes = day.iconRes, modifier = Modifier.size(DayIconSize))
        Text(
            text = day.low,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
        )
        Text(
            text = day.high,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
        )
    }
}

@Preview(showBackground = true)
@Composable
fun DayRowPreview() {
    WeatherTheme {
        DayRow(
            day = DayRowUi(
                label = "Today",
                iconRes = WeatherDrawableProviderImpl().icon(WeatherCondition.RAIN, isDay = true),
                low = "23°",
                high = "31°",
            ),
        )
    }
}
