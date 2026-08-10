package com.interview.weatherforecast.feature.detail.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import com.interview.weatherforecast.feature.detail.HourCellUi

/** A fixed width so twenty-four cells scroll past at an even rhythm, whatever the label reads. */
private val CellWidth = 64.dp

private val HourIconSize = 32.dp

@Composable
internal fun HourCell(modifier: Modifier = Modifier, hour: HourCellUi) {
    Column(
        modifier = modifier.width(CellWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceXs),
    ) {
        Text(
            text = hour.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        WeatherIcon(iconRes = hour.iconRes, modifier = Modifier.size(HourIconSize))
        Text(
            text = hour.temperature,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Preview(showBackground = true)
@Composable
fun HourCellPreview() {
    WeatherTheme {
        HourCell(
            hour = HourCellUi(
                label = "15:00",
                iconRes = WeatherDrawableProviderImpl()
                    .icon(WeatherCondition.PARTLY_CLOUDY, isDay = true),
                temperature = "31°",
            ),
        )
    }
}
