package com.interview.weatherforecast.feature.detail.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.interview.weatherforecast.core.ui.theme.Dimen
import com.interview.weatherforecast.core.ui.theme.WeatherTheme
import com.interview.weatherforecast.feature.detail.R

private val FlagWidth = 24.dp
private val FlagHeight = 16.dp

/**
 * Everything here came with the navigation argument, so the header is painted before the forecast
 * is asked for and never changes once it arrives.
 */
@Composable
internal fun DetailHeader(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    flagUrl: String?,
    backLabel: String,
    onBack: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = Dimen.spaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                painter = painterResource(R.drawable.ic_back),
                contentDescription = backLabel,
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Dimen.spaceS),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    modifier = Modifier.weight(1f, fill = false),
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                // A null country code draws nothing rather than a placeholder box.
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
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DetailHeaderPreview() {
    WeatherTheme {
        DetailHeader(
            title = "Tokyo",
            subtitle = "Tokyo, Japan",
            flagUrl = null,
            backLabel = "Back",
            onBack = {},
        )
    }
}
