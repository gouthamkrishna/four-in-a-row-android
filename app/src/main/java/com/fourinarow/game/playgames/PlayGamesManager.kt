package com.fourinarow.game.playgames

import android.app.Activity
import com.google.android.gms.games.PlayGames

/**
 * UI-friendly snapshot of Google Play Games Services authentication state.
 */
data class PlayGamesState(
    val isSignedIn: Boolean = false,
    val playerName: String? = null,
    val isChecking: Boolean = false
)

/**
 * Thin wrapper over Google Play Games Services v2 sign-in & player profile APIs.
 * Structured so Achievements and Leaderboards clients can be added directly here later.
 */
object PlayGamesManager {

    /**
     * Checks automatic PGS v2 authentication on launch and fetches the player's gamer name if signed in.
     */
    fun checkAuthentication(
        activity: Activity,
        onResult: (PlayGamesState) -> Unit
    ) {
        try {
            val signInClient = PlayGames.getGamesSignInClient(activity)
            signInClient.isAuthenticated.addOnCompleteListener { authTask ->
                val isAuthenticated = authTask.isSuccessful && authTask.result?.isAuthenticated == true
                if (isAuthenticated) {
                    fetchPlayerProfile(activity, onResult)
                } else {
                    onResult(PlayGamesState(isSignedIn = false, playerName = null, isChecking = false))
                }
            }
        } catch (_: Throwable) {
            onResult(PlayGamesState(isSignedIn = false, playerName = null, isChecking = false))
        }
    }

    /**
     * Triggers an interactive Play Games sign-in prompt (e.g., if the player declined on cold start).
     */
    fun signIn(
        activity: Activity,
        onResult: (PlayGamesState) -> Unit
    ) {
        try {
            val signInClient = PlayGames.getGamesSignInClient(activity)
            signInClient.signIn().addOnCompleteListener { authTask ->
                val isAuthenticated = authTask.isSuccessful && authTask.result?.isAuthenticated == true
                if (isAuthenticated) {
                    fetchPlayerProfile(activity, onResult)
                } else {
                    onResult(PlayGamesState(isSignedIn = false, playerName = null, isChecking = false))
                }
            }
        } catch (_: Throwable) {
            onResult(PlayGamesState(isSignedIn = false, playerName = null, isChecking = false))
        }
    }

    private fun fetchPlayerProfile(
        activity: Activity,
        onResult: (PlayGamesState) -> Unit
    ) {
        try {
            PlayGames.getPlayersClient(activity).currentPlayer.addOnCompleteListener { playerTask ->
                val displayName = if (playerTask.isSuccessful) {
                    playerTask.result?.displayName
                } else {
                    null
                }
                onResult(
                    PlayGamesState(
                        isSignedIn = true,
                        playerName = displayName,
                        isChecking = false
                    )
                )
            }
        } catch (_: Throwable) {
            onResult(PlayGamesState(isSignedIn = true, playerName = null, isChecking = false))
        }
    }
}
