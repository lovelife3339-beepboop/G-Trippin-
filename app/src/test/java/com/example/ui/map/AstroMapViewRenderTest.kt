package com.example.ui.map

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.astro.PlanetType
import com.example.data.model.UserProfile
import com.example.ui.theme.AstrocartoTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AstroMapViewRenderTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun astroMapView_togglingGeodeticLocalSpaceAndCyclocartography_rendersWithoutDrawTextCrash() {
        val profile = UserProfile(
            displayName = "Test Traveler",
            birthDate = "1995-06-21",
            birthTime = "14:30",
            birthCity = "New York, USA",
            birthLatitude = 40.7128,
            birthLongitude = -74.0060
        )

        composeTestRule.setContent {
            AstrocartoTheme {
                AstroMapView(
                    userProfile = profile,
                    userLists = emptyList(),
                    onSaveInquiry = { _, _, _, _, _, _ -> },
                    onNavigateToAiWithLocation = { _, _, _, _ -> }
                )
            }
        }

        composeTestRule.waitForIdle()

        // Toggle all spatial & temporal map layers including Geodetic 0° Aries (original crash site)
        composeTestRule.onNodeWithTag("layer_chip_geodetic").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("layer_chip_local_space").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("layer_chip_cyclo").performClick()
        composeTestRule.waitForIdle()
    }
}
