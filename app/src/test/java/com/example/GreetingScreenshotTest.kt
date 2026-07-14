package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.data.Tournament
import com.example.ui.FeaturedTournamentCard
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class GreetingScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun greeting_screenshot() {
    val sampleTournament = Tournament(
        id = 1,
        title = "Elite Lone Wolf #402",
        rules = "১. কোনো হ্যাক ব্যবহার করা যাবে না।",
        entryFee = 50.0,
        prizePool = 500.0,
        playerSize = 16,
        type = "Lone Wolf (1v1)",
        status = "Ongoing",
        matchTime = System.currentTimeMillis(),
        currentRegisteredCount = 12
    )

    composeTestRule.setContent { 
      MyApplicationTheme { 
        FeaturedTournamentCard(
            tournament = sampleTournament,
            onClick = {}
        ) 
      } 
    }

    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/greeting.png")
  }
}
