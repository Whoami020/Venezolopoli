package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.annotation.RawRes
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Collections

enum class SoundEffect(@RawRes val resId: Int) {
    DICE_ROLL(R.raw.sfx_dice_roll),
    BUY_PROPERTY(R.raw.sfx_buy_property),
    RENT_PAYMENT(R.raw.sfx_rent_paid),
    CARD_DRAW(R.raw.sfx_card_draw),
    BUILD_UPGRADE(R.raw.sfx_build_upgrade),
    BANKRUPTCY(R.raw.sfx_bankruptcy),
    VICTORY(R.raw.sfx_victory)
}

/**
 * Manages playback and lifecycle of short game sound effects using Android [MediaPlayer].
 */
class GameAudioManager(
    private val context: Context,
    private val playerFactory: (Context, Int) -> MediaPlayer? = { ctx, resId ->
        MediaPlayer.create(ctx, resId)
    }
) {
    private val _isMuted = MutableStateFlow(false)
    val isMuted: StateFlow<Boolean> = _isMuted.asStateFlow()

    private val _lastPlayedEffect = MutableStateFlow<SoundEffect?>(null)
    val lastPlayedEffect: StateFlow<SoundEffect?> = _lastPlayedEffect.asStateFlow()

    private val activePlayers: MutableSet<MediaPlayer> =
        Collections.synchronizedSet(mutableSetOf())

    fun setMuted(muted: Boolean) {
        _isMuted.value = muted
        if (muted) {
            releaseAll()
        }
    }

    fun toggleMute(): Boolean {
        val next = !_isMuted.value
        setMuted(next)
        return next
    }

    fun play(effect: SoundEffect): Boolean {
        if (_isMuted.value) return false
        _lastPlayedEffect.value = effect

        val player = runCatching { playerFactory(context, effect.resId) }.getOrNull() ?: return true
        activePlayers.add(player)

        runCatching {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .build()
            )
            player.setOnCompletionListener { mp ->
                releasePlayer(mp)
            }
            player.setOnErrorListener { mp, _, _ ->
                releasePlayer(mp)
                true
            }
            player.start()
        }.onFailure {
            releasePlayer(player)
        }
        return true
    }

    fun activePlayerCount(): Int = activePlayers.size

    private fun releasePlayer(player: MediaPlayer) {
        activePlayers.remove(player)
        runCatching {
            if (player.isPlaying) {
                player.stop()
            }
        }
        runCatching { player.release() }
    }

    fun releaseAll() {
        val snapshot = synchronized(activePlayers) { activePlayers.toList() }
        snapshot.forEach { releasePlayer(it) }
    }
}
