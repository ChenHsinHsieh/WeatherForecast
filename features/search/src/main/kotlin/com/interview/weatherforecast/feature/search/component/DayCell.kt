package com.interview.weatherforecast.feature.search.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.interview.weatherforecast.core.domain.model.WeatherCondition
import com.interview.weatherforecast.core.ui.component.WeatherIcon
import com.interview.weatherforecast.core.ui.provider.WeatherDrawableProviderImpl
import com.interview.weatherforecast.core.ui.theme.Dimen
import com.interview.weatherforecast.core.ui.theme.WeatherTheme
import com.interview.weatherforecast.feature.search.DayCellUi

/** Seven of these share a card's width, so the icon is sized for the column rather than the row. */
private val DayIconSize = 28.dp

@Composable
internal fun DayCell(modifier: Modifier = Modifier, day: DayCellUi) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceXs),
    ) {
        Text(
            text = day.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        WeatherIcon(iconRes = day.iconRes, modifier = Modifier.size(DayIconSize))
        Text(
            text = day.high,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = day.low,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(showBackground = true)
@Composable
fun DayCellPreview() {
    WeatherTheme {
        DayCell(
            day = DayCellUi(
                label = "Today",
                iconRes = WeatherDrawableProviderImpl()
                    .icon(WeatherCondition.PARTLY_CLOUDY, isDay = true),
                high = "31°",
                low = "23°",
            ),
        )
    }
}
