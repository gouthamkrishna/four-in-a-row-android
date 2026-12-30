package com.fourinarow.game

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.fourinarow.game.engine.AiDifficulty
import com.fourinarow.game.engine.GameEngine
import com.fourinarow.game.engine.GameMode
import com.fourinarow.game.engine.GameState
import com.fourinarow.game.engine.Player
import com.fourinarow.game.ui.FourInARowScreen
import com.fourinarow.game.ui.GameUiState
import com.fourinarow.game.ui.GameViewModel
import com.fourinarow.game.ui.ThemePreference
import com.fourinarow.game.ui.theme.FourInARowTheme
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders genuine Android Jetpack Compose screenshots of [FourInARowScreen] using
 * Robolectric's native Skia/Android graphics engine at 7-inch and 10-inch tablet dimensions.
 *
 * Run with:
 *   ./gradlew testDebugUnitTest --tests "com.fourinarow.game.TabletScreenshotGeneratorTest" \
 *     -DgenerateTabletShots=true -DtabletShotsDir=/path/to/output
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class TabletScreenshotGeneratorTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var outputDir: File

    @Before
    fun setUp() {
        assumeTrue(System.getProperty("generateTabletShots") == "true")
        val dirPath = System.getProperty("tabletShotsDir")
            ?: error("System property tabletShotsDir must be provided")
        outputDir = File(dirPath).apply { mkdirs() }
    }

    private fun playMoves(initial: GameState, vararg cols: Int): GameState {
        var s = initial
        for (col in cols) {
            s = requireNotNull(GameEngine.dropDisc(s, col)) {
                "Illegal move col=$col on board"
            }
        }
        return s
    }

    private fun renderAndSave(
        fileName: String,
        uiState: GameUiState,
        darkTheme: Boolean
    ) {
        val vm = GameViewModel()
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            FourInARowTheme(darkTheme = darkTheme, dynamicColor = false) {
                FourInARowScreen(
                    uiState = uiState,
                    viewModel = vm
                )
            }
        }
        // Advance clock so animations settle cleanly on a crisp frame
        composeRule.mainClock.advanceTimeBy(1200L)
        composeRule.waitForIdle()

        val bitmap: Bitmap = try {
            composeRule.onRoot().captureToImage().asAndroidBitmap()
        } catch (_: Throwable) {
            var fallback: Bitmap? = null
            composeRule.activityRule.scenario.onActivity { activity ->
                val root = activity.window.decorView.rootView
                val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                root.draw(canvas)
                fallback = bmp
            }
            requireNotNull(fallback)
        }

        val outFile = File(outputDir, fileName)
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        println("SAVED_SHOT: ${outFile.absolutePath} (${bitmap.width}x${bitmap.height})")
    }

    // =========================================================================
    // 7-INCH TABLET SCREENSHOTS (1200x1920 Portrait & 1920x1200 Landscape)
    // =========================================================================

    @Test
    @Config(qualifiers = "w600dp-h960dp-xhdpi")
    fun tablet7in_1_light_vsAiReady() {
        val state = GameEngine.initialState(mode = GameMode.VS_AI, aiDifficulty = AiDifficulty.MEDIUM)
        renderAndSave(
            fileName = "7in/tablet-7in-1-light-home.png",
            uiState = GameUiState(
                gameState = state,
                themePreference = ThemePreference.LIGHT
            ),
            darkTheme = false
        )
    }

    @Test
    @Config(qualifiers = "w600dp-h960dp-xhdpi")
    fun tablet7in_2_dark_midgameVsHardAi() {
        val initial = GameEngine.initialState(mode = GameMode.VS_AI, aiDifficulty = AiDifficulty.HARD)
        val midgame = playMoves(initial, 3, 3, 2, 4, 2, 2, 4, 5, 1, 3)
        renderAndSave(
            fileName = "7in/tablet-7in-2-dark-midgame.png",
            uiState = GameUiState(
                gameState = midgame,
                themePreference = ThemePreference.DARK
            ),
            darkTheme = true
        )
    }

    @Test
    @Config(qualifiers = "w600dp-h960dp-xhdpi")
    fun tablet7in_3_light_youWinDiagonal() {
        val initial = GameEngine.initialState(mode = GameMode.VS_AI, aiDifficulty = AiDifficulty.MEDIUM)
        // Red builds winning diagonal (5,1)-(4,2)-(3,3)-(2,4)
        val wonState = playMoves(
            initial,
            1, 2, 2, 3, 3, 4, 3, 4, 4, 6, 4
        )
        renderAndSave(
            fileName = "7in/tablet-7in-3-light-win.png",
            uiState = GameUiState(
                gameState = wonState,
                themePreference = ThemePreference.LIGHT
            ),
            darkTheme = false
        )
    }

    @Test
    @Config(qualifiers = "w960dp-h600dp-xhdpi")
    fun tablet7in_4_dark_landscapeAiWin() {
        val initial = GameEngine.initialState(mode = GameMode.VS_AI, aiDifficulty = AiDifficulty.HARD)
        // Yellow (AI) wins diagonally at (5,3)-(4,4)-(3,5)-(2,6)
        val aiWinState = playMoves(
            initial,
            2, 3,
            4, 4,
            5, 5,
            6, 5,
            6, 6,
            1, 6
        )
        renderAndSave(
            fileName = "7in/tablet-7in-4-dark-landscape.png",
            uiState = GameUiState(
                gameState = aiWinState,
                themePreference = ThemePreference.DARK
            ),
            darkTheme = true
        )
    }

    // =========================================================================
    // 10-INCH TABLET SCREENSHOTS (2560x1600 Landscape & 1600x2560 Portrait)
    // =========================================================================

    @Test
    @Config(qualifiers = "w1280dp-h800dp-xhdpi")
    fun tablet10in_1_light_landscapeMidgame() {
        val initial = GameEngine.initialState(mode = GameMode.VS_AI, aiDifficulty = AiDifficulty.MEDIUM)
        val midgame = playMoves(initial, 3, 2, 3, 3, 4, 2, 5, 4, 1, 5)
        renderAndSave(
            fileName = "10in/tablet-10in-1-light-landscape.png",
            uiState = GameUiState(
                gameState = midgame,
                themePreference = ThemePreference.LIGHT
            ),
            darkTheme = false
        )
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-xhdpi")
    fun tablet10in_2_dark_landscapeWin() {
        val initial = GameEngine.initialState(mode = GameMode.VS_AI, aiDifficulty = AiDifficulty.HARD)
        val wonState = playMoves(
            initial,
            1, 2, 2, 3, 3, 4, 3, 4, 4, 6, 4
        )
        renderAndSave(
            fileName = "10in/tablet-10in-2-dark-landscape-win.png",
            uiState = GameUiState(
                gameState = wonState,
                themePreference = ThemePreference.DARK
            ),
            darkTheme = true
        )
    }

    @Test
    @Config(qualifiers = "w1280dp-h800dp-xhdpi")
    fun tablet10in_3_light_twoPlayerMode() {
        val initial = GameEngine.initialState(mode = GameMode.TWO_PLAYER)
        val twoPlayer = playMoves(initial, 3, 3, 2, 4, 4, 2, 5, 1)
        renderAndSave(
            fileName = "10in/tablet-10in-3-light-2player.png",
            uiState = GameUiState(
                gameState = twoPlayer,
                redPlayerName = "Alex",
                yellowPlayerName = "Sam",
                themePreference = ThemePreference.LIGHT
            ),
            darkTheme = false
        )
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp-xhdpi")
    fun tablet10in_4_dark_portraitWin() {
        val initial = GameEngine.initialState(mode = GameMode.VS_AI, aiDifficulty = AiDifficulty.MEDIUM)
        val aiWinState = playMoves(
            initial,
            2, 3,
            4, 4,
            5, 5,
            6, 5,
            6, 6,
            1, 6
        )
        renderAndSave(
            fileName = "10in/tablet-10in-4-dark-portrait-win.png",
            uiState = GameUiState(
                gameState = aiWinState,
                themePreference = ThemePreference.DARK
            ),
            darkTheme = true
        )
    }

    private fun renderHowToPlaySlide(page: Int) {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            FourInARowTheme(darkTheme = true, dynamicColor = false) {
                androidx.compose.material3.Surface(
                    color = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    com.fourinarow.game.ui.components.HowToPlaySheetContent(
                        onDismiss = {},
                        initialPage = page
                    )
                }
            }
        }
        composeRule.mainClock.advanceTimeBy(700L)
        var bitmap: Bitmap? = null
        composeRule.activityRule.scenario.onActivity { activity ->
            val root = activity.window.decorView.rootView
            val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
            root.draw(Canvas(bmp))
            bitmap = bmp
        }
        val outFile = File(outputDir, "preview/how-to-play-slide-${page + 1}.png")
        outFile.parentFile?.mkdirs()
        FileOutputStream(outFile).use { requireNotNull(bitmap).compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun preview_phone_howToPlay_slide1() = renderHowToPlaySlide(0)

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun preview_phone_howToPlay_slide2() = renderHowToPlaySlide(1)

    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun preview_phone_howToPlay_slide3() = renderHowToPlaySlide(2)
}
