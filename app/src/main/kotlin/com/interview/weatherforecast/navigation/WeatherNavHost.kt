package com.interview.weatherforecast.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.interview.weatherforecast.feature.detail.DetailScreen
import com.interview.weatherforecast.feature.search.SearchScreen
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * Route arguments are read here and handed to the ViewModel through `parametersOf`, so no screen
 * has to pull them out of a `SavedStateHandle` and assert they are there.
 */
@Composable
fun WeatherNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = AppRoute.SearchRoute,
        modifier = modifier,
    ) {
        composable<AppRoute.SearchRoute> {
            SearchScreen(
                onCityClick = { city -> navController.navigate(city.toDetailRoute()) },
            )
        }
        composable<AppRoute.DetailRoute> { entry ->
            val city = entry.toRoute<AppRoute.DetailRoute>().toCity()
            DetailScreen(
                viewModel = koinViewModel { parametersOf(city) },
                onBack = { navController.popBackStack() },
            )
        }
    }
}
