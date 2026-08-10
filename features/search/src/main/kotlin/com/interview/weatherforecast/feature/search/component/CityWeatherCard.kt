package com.interview.weatherforecast.feature.search.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.ui.R
import com.interview.weatherforecast.core.ui.component.shimmerEffect
import com.interview.weatherforecast.core.ui.theme.Dimen
import com.interview.weatherforecast.core.ui.theme.WeatherTheme
import com.interview.weatherforecast.feature.search.CityCardUi
import com.interview.weatherforecast.feature.search.DayCellUi

/** Holds the row of seven days, and keeps an unloaded card from resizing when it fills in. */
private val CardMinHeight = 168.dp

private val FlagWidth = 24.dp
private val FlagHeight = 16.dp

@Composable
internal fun CityWeatherCard(
    modifier: Modifier = Modifier,
    card: CityCardUi,
    rightCornerContent: @Composable ColumnScope.() -> Unit = {},
    onClick: () -> Unit,
) {
    when (card) {
        is CityCardUi.Loaded -> LoadedCard(
            modifier = modifier,
            card = card,
            rightCornerContent = rightCornerContent,
            onClick = onClick,
        )

        is CityCardUi.Failed -> ErrorCard(
            modifier = modifier,
            name = card.city.name,
            flagUrl = card.flagUrl,
            subtitle = card.subtitle,
            backgroundRes = card.backgroundRes,
            message = card.message,
            rightCornerContent = rightCornerContent,
            onClick = onClick,
        )

        is CityCardUi.Loading -> LoadingCard(
            modifier = modifier,
            card = card,
            rightCornerContent = rightCornerContent,
            onClick = onClick,
        )

        is CityCardUi.NotRequested -> ErrorCard(
            modifier = modifier,
            name = card.city.name,
            flagUrl = card.flagUrl,
            subtitle = card.subtitle,
            backgroundRes = card.backgroundRes,
            message = null,
            rightCornerContent = rightCornerContent,
            onClick = onClick,
        )
    }
}

@Composable
private fun LoadedCard(
    modifier: Modifier = Modifier,
    card: CityCardUi.Loaded,
    rightCornerContent: @Composable ColumnScope.() -> Unit,
    onClick: () -> Unit,
) {
    CardSurface(modifier = modifier, onClick = onClick) {
        Image(
            painter = painterResource(card.backgroundRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Column(
            modifier = Modifier.padding(Dimen.spaceM),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        ) {
            CityName(
                name = card.city.name,
                subTitle = card.subtitle,
                flagUrl = card.flagUrl,
                rightCornerContent = rightCornerContent,
            )
            CurrentWeather(
                temperature = card.temperature,
                conditionText = card.conditionText,
                highLow = card.highLow
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                card.days.forEach { day -> DayCell(day = day) }
            }
        }
    }
}

@Composable
private fun LoadingCard(
    modifier: Modifier = Modifier,
    card: CityCardUi.Loading,
    rightCornerContent: @Composable ColumnScope.() -> Unit,
    onClick: () -> Unit,
) {
    val shimmerShape = RoundedCornerShape(Dimen.spaceXs)
    CardSurface(modifier = modifier, onClick = onClick) {
        Image(
            painter = painterResource(card.backgroundRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Column(
            modifier = Modifier.padding(Dimen.spaceM),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        ) {
            CityName(
                name = card.city.name,
                subTitle = card.subtitle,
                flagUrl = card.flagUrl,
                rightCornerContent = rightCornerContent
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(Dimen.spaceXs)
            ) {
                Spacer(Modifier.size(width = 50.dp, height = 45.dp).clip(shimmerShape).shimmerEffect())
                Spacer(Modifier.size(width = 100.dp, height = 20.dp).clip(shimmerShape).shimmerEffect())
                Spacer(Modifier.size(width = 80.dp, height = 18.dp).clip(shimmerShape).shimmerEffect())
            }

            Spacer(Modifier.fillMaxWidth().height(50.dp).clip(shimmerShape).shimmerEffect())
        }
    }
}

@Composable
private fun ErrorCard(
    modifier: Modifier = Modifier,
    name: String,
    flagUrl: String?,
    subtitle: String,
    backgroundRes: Int,
    message: String?,
    rightCornerContent: @Composable ColumnScope.() -> Unit,
    onClick: () -> Unit,
) {
    CardSurface(modifier = modifier, onClick = onClick) {
        Image(
            painter = painterResource(backgroundRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Column(
            modifier = Modifier.padding(Dimen.spaceM),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        ) {
            CityName(
                name = name,
                subTitle = subtitle,
                flagUrl = flagUrl,
                rightCornerContent = rightCornerContent,
            )
            if (!message.isNullOrBlank()) {
                Text(
                    modifier = Modifier.fillMaxWidth(),
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun CardSurface(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = CardMinHeight)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        content = content,
    )
}

/** A null country code draws nothing rather than a placeholder box. */
@Composable
private fun CityName(
    modifier: Modifier = Modifier,
    name: String,
    subTitle: String,
    flagUrl: String?,
    rightCornerContent: @Composable ColumnScope.() -> Unit,
) {
    Row(modifier = modifier) {
        Column(modifier = Modifier) {
            Row(
                modifier = Modifier,
                horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    modifier = Modifier.weight(1f, fill = false),
                    text = name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (flagUrl != null) {
                    AsyncImage(
                        model = flagUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .size(width = FlagWidth, height = FlagHeight)
                            .clip(MaterialTheme.shapes.extraSmall),
                    )
                }
            }
            if (subTitle.isNotEmpty()) {
                Text(
                    text = subTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Column(modifier = Modifier.align(Alignment.CenterVertically)) {
            rightCornerContent()
        }
    }
}

@Composable
private fun CurrentWeather(
    modifier: Modifier = Modifier,
    temperature: String,
    conditionText: String,
    highLow: String,
) {
    Column(modifier = modifier) {
        Text(
            text = temperature,
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = conditionText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = highLow,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CityWeatherCardPreview() {
    WeatherTheme {
        CityWeatherCard(
            card = CityCardUi.Loaded(
                city = City(
                    id = 1L,
                    name = "Tokyo",
                    admin1 = "Tokyo",
                    country = "Japan",
                    countryCode = "JP",
                    latitude = 35.6895,
                    longitude = 139.6917,
                ),
                flagUrl = null,
                subtitle = "Tokyo, Japan",
                temperature = "31°",
                conditionText = "Partly cloudy",
                highLow = "H:31° L:23°",
                backgroundRes = R.drawable.bg_weather_clear_day,
                days = listOf("Today", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").map { label ->
                    DayCellUi(
                        label = label,
                        iconRes = R.drawable.ic_weather_overcast_day,
                        high = "31°",
                        low = "23°",
                    )
                },
            ),
            onClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CityWeatherCardLoadingPreview() {
    WeatherTheme {
        CityWeatherCard(
            card = CityCardUi.Loading(
                city = City(
                    id = 1L,
                    name = "Tokyo",
                    admin1 = "Tokyo",
                    country = "Japan",
                    countryCode = "JP",
                    latitude = 35.6895,
                    longitude = 139.6917,
                ),
                flagUrl = null,
                subtitle = "Tokyo, Japan",
                backgroundRes = R.drawable.bg_weather_unknown_day
            ),
            onClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CityWeatherCardErrorPreview() {
    WeatherTheme {
        CityWeatherCard(
            card = CityCardUi.Failed(
                city = City(
                    id = 1L,
                    name = "Tokyo",
                    admin1 = "Tokyo",
                    country = "Japan",
                    countryCode = "JP",
                    latitude = 35.6895,
                    longitude = 139.6917,
                ),
                flagUrl = null,
                subtitle = "Tokyo, Japan",
                backgroundRes = R.drawable.bg_weather_unknown_day,
                message = "No network"
            ),
            onClick = {},
        )
    }
}
