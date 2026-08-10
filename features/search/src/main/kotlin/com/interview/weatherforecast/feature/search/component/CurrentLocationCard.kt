package com.interview.weatherforecast.feature.search.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.ui.R
import com.interview.weatherforecast.core.ui.theme.Dimen
import com.interview.weatherforecast.core.ui.theme.WeatherTheme
import com.interview.weatherforecast.feature.search.CityCardUi
import com.interview.weatherforecast.feature.search.CurrentLocationUi
import com.interview.weatherforecast.feature.search.DayCellUi
import com.interview.weatherforecast.feature.search.R as SearchR

/** Shorter than a city card: an unloaded card carries a title and a prompt, nothing else. */
private val CardHeight = 72.dp

private val SpinnerSize = 20.dp

private val SpinnerStroke = 2.dp

private const val PromptMaxLines = 2

/** The pin rides on a full-colour card once loaded, so it sits back rather than competing. */
private const val PinAlpha = 0.6f

/**
 * Every state but [CurrentLocationUi.Loaded] is the same greyed-out card wearing a different
 * prompt, so a tap never moves the row it sits in.
 */
@Composable
internal fun CurrentLocationCard(
    modifier: Modifier = Modifier,
    state: CurrentLocationUi,
    onClick: () -> Unit,
) {
    when (state) {
        is CurrentLocationUi.Init,
        is CurrentLocationUi.Idle,
        is CurrentLocationUi.RequestingPermission -> {
            UnloadedCard(
                modifier = modifier,
                title = state.title,
                onClick = onClick,
            )
        }

        is CurrentLocationUi.Locating -> {
            UnloadedCard(
                modifier = modifier,
                title = state.title,
                isLoading = true,
                onClick = onClick,
            )
        }

        is CurrentLocationUi.PermanentlyDenied -> UnloadedCard(
            modifier = modifier,
            title = state.title,
            descriptionTitle = state.message,
            onClick = onClick,
        )

        is CurrentLocationUi.Failed -> UnloadedCard(
            modifier = modifier,
            title = state.title,
            descriptionTitle = state.message,
            descriptionTextColor = MaterialTheme.colorScheme.error,
            onClick = onClick,
        )

        is CurrentLocationUi.Loaded -> {
            CityWeatherCard(
                modifier = modifier,
                card = state.card,
                // Decorative: the card's own title already says where this forecast is from.
                rightCornerContent = {
                    Icon(
                        modifier = Modifier.alpha(PinAlpha),
                        painter = painterResource(SearchR.drawable.ic_location),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                onClick = onClick,
            )
        }
    }
}

@Composable
private fun UnloadedCard(
    modifier: Modifier = Modifier,
    title: String,
    descriptionTitle: String? = null,
    descriptionTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    isLoading: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            // A minimum rather than a fixed height: a long prompt or a large font scale has to
            // grow the card, not be clipped by it.
            .heightIn(min = CardHeight)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = Dimen.spaceM),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimen.spaceM),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(SearchR.drawable.ic_location),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (descriptionTitle != null) {
                    Text(
                        text = descriptionTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = descriptionTextColor,
                        maxLines = PromptMaxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(SpinnerSize),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    strokeWidth = SpinnerStroke,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun CurrentLocationCardIdlePreview() {
    WeatherTheme {
        CurrentLocationCard(
            state = CurrentLocationUi.Idle("Request Location Permission"),
            onClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CurrentLocationCardLocatingPreview() {
    WeatherTheme {
        CurrentLocationCard(
            state = CurrentLocationUi.Locating(title = "Locating..."),
            onClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CurrentLocationCardPermanentlyDeniedPreview() {
    WeatherTheme {
        CurrentLocationCard(
            state = CurrentLocationUi.PermanentlyDenied(
                title = "Request Location Permission",
                message = "Location access is off. Tap to open settings."
            ),
            onClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CurrentLocationCardFailedPreview() {
    WeatherTheme {
        CurrentLocationCard(
            state = CurrentLocationUi.Failed(title = "Request Current Location", message = "Your location is unavailable"),
            onClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CurrentLocationCardLoadedPreview() {
    val city = City(
        id = 0L,
        name = "Taipei",
        admin1 = "Taipei",
        country = "Taiwan",
        countryCode = "TW",
        latitude = 25.0330,
        longitude = 121.5654,
    )
    WeatherTheme {
        CurrentLocationCard(
            state = CurrentLocationUi.Loaded(
                title = "Current Location",
                city = city,
                card = CityCardUi.Loaded(
                    city = city,
                    flagUrl = null,
                    subtitle = "Taipei, Taiwan",
                    backgroundRes = R.drawable.bg_weather_clear_day,
                    temperature = "31°",
                    conditionText = "Clear",
                    highLow = "H:31° L:23°",
                    days = listOf("Today", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").map { label ->
                        DayCellUi(
                            label = label,
                            iconRes = R.drawable.ic_weather_clear_day,
                            high = "31°",
                            low = "23°",
                        )
                    },
                ),
            ),
            onClick = {},
        )
    }
}
