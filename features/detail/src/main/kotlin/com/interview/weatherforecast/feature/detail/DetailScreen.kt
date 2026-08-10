package com.interview.weatherforecast.feature.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.interview.weatherforecast.core.domain.model.City
import com.interview.weatherforecast.core.domain.model.WeatherCondition
import com.interview.weatherforecast.core.ui.R
import com.interview.weatherforecast.core.ui.component.ErrorState
import com.interview.weatherforecast.core.ui.component.shimmerEffect
import com.interview.weatherforecast.core.ui.theme.Dimen
import com.interview.weatherforecast.core.ui.theme.WeatherTheme
import com.interview.weatherforecast.feature.detail.component.DayRow
import com.interview.weatherforecast.feature.detail.component.DetailHeader
import com.interview.weatherforecast.feature.detail.component.HourCell
import com.interview.weatherforecast.feature.detail.component.WeatherHero
import com.interview.weatherforecast.feature.detail.text.DetailTextProvider
import org.koin.compose.koinInject

private val HeroSize = 160.dp

/**
 * The ViewModel has no default: it is built with the `City` the NavHost rebuilt from the route, so
 * the caller supplies it through Koin `parametersOf`. There is no effect channel to collect.
 */
@Composable
fun DetailScreen(
    modifier: Modifier = Modifier,
    viewModel: DetailViewModel,
    onBack: () -> Unit,
    text: DetailTextProvider = koinInject(),
) {
    val uiState by viewModel.state.collectAsStateWithLifecycle()

    // Entering the screen is what asks for the forecast. A configuration change composes this
    // again over the surviving ViewModel, and the reducer drops the repeat: `Load` leaves `Init`
    // alone. The stateless composable below stays free of it.
    LaunchedEffect(viewModel) {
        viewModel.onIntent(DetailIntent.Load)
    }

    DetailScreen(
        modifier = modifier,
        uiState = uiState,
        text = text,
        onIntent = viewModel::onIntent,
        onBack = onBack,
    )
}

@Composable
internal fun DetailScreen(
    modifier: Modifier = Modifier,
    uiState: DetailUiState,
    text: DetailTextProvider,
    onIntent: (DetailIntent) -> Unit,
    onBack: () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Outside the `when`, so the header is on screen while the forecast is still in flight and
        // the way back stays reachable when it fails.
        DetailHeader(
            modifier = Modifier.padding(vertical = Dimen.spaceS),
            title = uiState.title,
            subtitle = uiState.subtitle,
            flagUrl = uiState.flagUrl,
            backLabel = text.back,
            onBack = onBack,
        )
        when (val content = uiState.content) {
            DetailContent.Init -> LoadingShimmer()
            DetailContent.Loading -> LoadingShimmer()

            is DetailContent.Failed -> ErrorState(
                message = content.message,
                retryLabel = text.retry,
                onRetry = { onIntent(DetailIntent.Retry) },
                modifier = Modifier.fillMaxSize(),
            )

            is DetailContent.Content -> Forecast(content = content, text = text)
        }
    }
}

/**
 * One scrolling column rather than a `LazyColumn`: seven rows never justify nesting a lazy list
 * inside a parent that already scrolls.
 */
@Composable
private fun Forecast(
    modifier: Modifier = Modifier,
    content: DetailContent.Content,
    text: DetailTextProvider,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = Dimen.spaceL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
    ) {
        WeatherHero(
            animationRes = content.heroAnimationRes,
            modifier = Modifier.size(HeroSize),
        )
        Text(
            text = content.temperature,
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = content.conditionText,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = content.highLow,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SectionTitle(title = text.nextHours)
        LazyRow(
            contentPadding = PaddingValues(horizontal = Dimen.spaceM),
            horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
        ) {
            // No key: the row is a fixed twenty-four cells that are replaced wholesale, and an
            // hour label is not unique enough to risk a duplicate-key crash.
            items(items = content.hours) { hour ->
                HourCell(hour = hour)
            }
        }

        SectionTitle(title = text.nextDays)
        Column(modifier = Modifier.padding(horizontal = Dimen.spaceM)) {
            content.days.forEach { day -> DayRow(day = day) }
        }
    }
}

@Composable
private fun SectionTitle(modifier: Modifier = Modifier, title: String) {
    Text(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimen.spaceM, vertical = Dimen.spaceS),
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
    )
}

@Composable
private fun LoadingShimmer(modifier: Modifier = Modifier) {
    val shimmerShape = RoundedCornerShape(Dimen.spaceS)
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = Dimen.spaceM)
            .padding(bottom = Dimen.spaceL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimen.spaceM),
    ) {
        Spacer(
            modifier = Modifier
                .size(HeroSize)
                .clip(shimmerShape)
                .shimmerEffect()
        )
        Spacer(
            modifier = Modifier
                .size(width = 100.dp, height = 80.dp)
                .clip(shimmerShape)
                .shimmerEffect()
        )
        Spacer(
            modifier = Modifier
                .size(width = 95.dp, height = 18.dp)
                .clip(shimmerShape)
                .shimmerEffect()
        )
        Spacer(
            modifier = Modifier
                .size(width = 90.dp, height = 16.dp)
                .clip(shimmerShape)
                .shimmerEffect()
        )
        Box(Modifier.fillMaxWidth()) {
            Spacer(
                modifier = Modifier
                    .size(width = 90.dp, height = 18.dp)
                    .clip(shimmerShape)
                    .shimmerEffect()
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(Dimen.spaceM),
        ) {
            repeat(12) {
                item {
                    Spacer(
                        modifier = Modifier
                            .size(width = 50.dp, height = 70.dp)
                            .clip(shimmerShape)
                            .shimmerEffect()
                    )
                }
            }
        }

        Box(Modifier.fillMaxWidth()) {
            Spacer(
                modifier = Modifier
                    .size(width = 80.dp, height = 18.dp)
                    .clip(shimmerShape)
                    .shimmerEffect()
            )
        }

        Column(
            modifier = Modifier.padding(top = Dimen.spaceL),
            verticalArrangement = Arrangement.spacedBy(Dimen.spaceL)) {
            repeat(7) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .clip(shimmerShape)
                        .shimmerEffect()
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DetailScreenPreview() {
    WeatherTheme {
        DetailScreen(
            uiState = DetailUiState(
                city = PREVIEW_CITY,
                title = "Tokyo",
                subtitle = "Tokyo, Japan",
                flagUrl = null,
                content = DetailContent.Content(
                    temperature = "31°",
                    conditionText = "Partly cloudy",
                    highLow = "H:31° L:23°",
                    heroAnimationRes = R.raw.anim_weather_partly_cloudy_day,
                    hours = List(24) { index ->
                        HourCellUi(
                            label = "%02d:00".format(index),
                            iconRes = R.drawable.ic_weather_clear_day,
                            temperature = "28°",
                        )
                    },
                    days = listOf("Today", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").map { label ->
                        DayRowUi(
                            label = label,
                            iconRes = R.drawable.ic_weather_overcast_day,
                            low = "23°",
                            high = "31°",
                        )
                    },
                ),
            ),
            text = PreviewDetailTextProvider(),
            onIntent = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
fun DetailScreenLoadingPreview() {
    WeatherTheme {
        DetailScreen(
            uiState = DetailUiState(
                city = PREVIEW_CITY,
                title = "Tokyo",
                subtitle = "Tokyo, Japan",
                flagUrl = null,
                content = DetailContent.Loading,
            ),
            text = PreviewDetailTextProvider(),
            onIntent = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
fun DetailScreenFailedPreview() {
    WeatherTheme {
        DetailScreen(
            uiState = DetailUiState(
                city = PREVIEW_CITY,
                title = "Tokyo",
                subtitle = "Tokyo, Japan",
                flagUrl = null,
                content = DetailContent.Failed(message = "No internet connection"),
            ),
            text = PreviewDetailTextProvider(),
            onIntent = {},
            onBack = {},
        )
    }
}

private val PREVIEW_CITY = City(
    id = 1L,
    name = "Tokyo",
    admin1 = "Tokyo",
    country = "Japan",
    countryCode = "JP",
    latitude = 35.6895,
    longitude = 139.6917,
)

private class PreviewDetailTextProvider : DetailTextProvider {
    override val nextHours = "Next 24 hours"
    override val nextDays = "Next 7 days"
    override val today = "Today"
    override val retry = "Retry"
    override val back = "Back"
    override fun temperature(celsius: Double) = "31°"
    override fun highLow(high: Double, low: Double) = "H:31° L:23°"
    override fun condition(condition: WeatherCondition) = "Partly cloudy"
    override fun errorMessage(error: Throwable) = "Something went wrong"
}
