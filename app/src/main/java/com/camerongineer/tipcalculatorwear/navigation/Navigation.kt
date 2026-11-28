package com.camerongineer.tipcalculatorwear.navigation

import android.content.res.Configuration
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.navigation.NavHostController
import androidx.navigation.navigation
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import com.camerongineer.tipcalculatorwear.data.preferences.DataStoreManager
import com.camerongineer.tipcalculatorwear.presentation.PickerScreen
import com.camerongineer.tipcalculatorwear.presentation.SettingsScreen
import com.camerongineer.tipcalculatorwear.presentation.SettingsViewModel
import com.camerongineer.tipcalculatorwear.presentation.SplitCalcScreen
import com.camerongineer.tipcalculatorwear.presentation.SplitViewModel
import com.camerongineer.tipcalculatorwear.presentation.TipCalcScreen
import com.camerongineer.tipcalculatorwear.presentation.TipCalcViewModel
import com.camerongineer.tipcalculatorwear.presentation.constants.OptionsLists
import com.camerongineer.tipcalculatorwear.presentation.theme.Theme
import com.camerongineer.tipcalculatorwear.presentation.theme.TipCalculatorWearTheme
import com.camerongineer.tipcalculatorwear.utils.getLocale
import com.camerongineer.tipcalculatorwear.utils.getTipLanguage
import java.util.Locale

@Composable
fun Navigation(navController: NavHostController) {
    val context = LocalContext.current
    // One manager per host context: each recomposition used to build a new one,
    // which re-seeded every collectAsState below from its initial value.
    val dataStoreManager = remember(context) { DataStoreManager(context) }
    val themeName by dataStoreManager.themeFlow.collectAsState(Theme.Dark.name)
    val languageCode = dataStoreManager.languageFlow.collectAsState("")

    val localizedContext = remember(languageCode.value, context) {
        if (languageCode.value.isEmpty()) {
            context
        } else {
            val locale = getLocale(languageCode.value)
            Locale.setDefault(locale)
            val config = Configuration(context.resources.configuration)
            config.setLocale(locale)
            context.createConfigurationContext(config)
        }
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalResources provides localizedContext.resources,
    ) {
        AppNavHost(
            dataStoreManager = dataStoreManager,
            navController = navController,
            themeName = themeName,
        )
    }
}

@Composable
private fun AppNavHost(
    dataStoreManager: DataStoreManager,
    navController: NavHostController,
    themeName: String
) {
    // ONE theme above the SwipeDismissableNavHost: a theme-flow write
    // invalidates the MaterialTheme colors ambient for every destination,
    // so the current screen re-colors in place. (Per-destination wrappers
    // kept the palette stale until the destination was re-entered.)
    //
    // ViewModels live here, not in the NavHost builder block: NavHost remembers
    // that block, so rebuilding it would hand every destination a fresh
    // ViewModel - re-read settings, reset the settings list's "first launch"
    // scroll, and re-capture the arguments of routes already on the backstack.
    val tipCalcViewModel = remember(dataStoreManager) { TipCalcViewModel(dataStoreManager) }
    val settingsViewModel = remember(dataStoreManager) { SettingsViewModel(dataStoreManager) }

    TipCalculatorWearTheme(themeName) {
        SwipeDismissableNavHost(
            navController = navController,
            startDestination = Screen.MainScreen.route
        ) {
            composable(route = Screen.MainScreen.route) {
                TipCalcScreen(
                    tipCalcViewModel = tipCalcViewModel,
                    onSettingsButtonClicked = {
                        settingsViewModel.setIsFirstLaunchedTrue()
                        navController.navigate("settings") },
                    onSplitButtonClicked = { navController.navigate(Screen.SplitScreen.route) }
                )
                Log.d("NAV", "To Main Screen")
            }
            composable(route = Screen.SplitScreen.route) {
                val splitViewModel = SplitViewModel(
                    dataStore = dataStoreManager,
                    subTotal = tipCalcViewModel.subTotal.intValue,
                    tipAmount = tipCalcViewModel.tipAmount.intValue
                )
                SplitCalcScreen(
                    splitViewModel = splitViewModel,
                    onBackButtonPressed = navController::navigateUp
                )
                Log.d("NAV", "To Split Screen")
            }
            navigation(
                startDestination = Screen.SettingsScreen.route,
                route = "settings"
            ) {
                composable(route = Screen.SettingsScreen.route) {
                    SettingsScreen(
                        settingsViewModel = settingsViewModel,
                        navigateToDefaultTipScreen = {
                            navController.navigate(Screen.DefaultTipScreen.route) },
                        navigateToRoundingNumScreen = {
                            navController.navigate(Screen.RoundingNumScreen.route) },
                        navigateToDefaultSplitScreen = {
                            navController.navigate(Screen.DefaultSplitScreen.route) },
                        navigateToLanguageSelectionScreen = {
                            navController.navigate(Screen.LanguageSelectionScreen.route) },
                        navigateToCurrencySelectionScreen = {
                            navController.navigate(Screen.CurrencySelectionScreen.route) },
                        onBackButtonPressed = { navController.popBackStack(route = "settings", inclusive = true) }
                    )
                    Log.d("NAV", "To Settings Screen")
                }
                composable(route = Screen.DefaultTipScreen.route) {
                    PickerScreen(
                        initialValue = settingsViewModel.defaultTipPercentage.intValue,
                        optionsList = OptionsLists.TIP_PERCENT_OPTIONS,
                        onSubmitPressed = {
                            settingsViewModel.setDefaultTipPercentage(it)
                            navController.navigateUp()
                        }
                    )
                    Log.d("NAV", "To Default Tip Picker Screen")
                }
                composable(route = Screen.DefaultSplitScreen.route) {
                    PickerScreen(
                        initialValue = settingsViewModel.defaultNumSplit.intValue,
                        optionsList = OptionsLists.NUM_SPLIT_OPTIONS,
                        onSubmitPressed = {
                            settingsViewModel.setDefaultNumSplit(it)
                            navController.navigateUp()
                        }
                    )
                    Log.d("NAV", "To Default Split Picker Screen")
                }
                composable(route = Screen.RoundingNumScreen.route) {
                    PickerScreen(
                        initialValue = settingsViewModel.roundingNum.intValue,
                        optionsList = OptionsLists.ROUNDING_INCREMENTS,
                        onSubmitPressed = {
                            settingsViewModel.setRoundingNum(it)
                            tipCalcViewModel.roundingNum.intValue = it
                            navController.navigateUp()
                        }
                    )
                    Log.d("NAV", "To Rounding Num Picker Screen")
                }
                composable(route = Screen.LanguageSelectionScreen.route) {
                    PickerScreen(
                        initialValue = getTipLanguage(settingsViewModel.languageCode.value),
                        optionsList = OptionsLists.LANGUAGE_OPTIONS,
                        isResourceString = true,
                        onSubmitPressed = {
                            settingsViewModel.saveLanguage(it)
                            navController.navigateUp()
                        }
                    )
                    Log.d("NAV", "To Language Selection Screen")
                }
                composable(route = Screen.CurrencySelectionScreen.route) {
                    PickerScreen(
                        initialValue = settingsViewModel.currencyCode.value,
                        optionsList = OptionsLists.CURRENCY_OPTIONS,
                        onSubmitPressed = {
                            settingsViewModel.setCurrencySymbol(it)
                            navController.navigateUp()
                        }
                    )
                    Log.d("NAV", "To Currency Selection Screen")
                }
            }
        }
    }
}
