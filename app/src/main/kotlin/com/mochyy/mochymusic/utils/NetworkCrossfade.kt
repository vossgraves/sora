package com.mochyy.mochymusic.utils

import coil3.decode.DataSource
import coil3.request.SuccessResult
import coil3.transition.CrossfadeTransition
import coil3.transition.Transition
import coil3.transition.TransitionTarget

/**
 * A cover that came from the memory or disk cache was already there as far as the listener is
 * concerned, so it appears at once; only a fresh download fades in. Fading cached art is what made
 * a cold start look like every thumbnail was being fetched again.
 */
class NetworkCrossfade(private val durationMillis: Int) : Transition.Factory {
    override fun create(target: TransitionTarget, result: coil3.request.ImageResult): Transition {
        val fromNetwork = result is SuccessResult && result.dataSource == DataSource.NETWORK
        return if (fromNetwork) {
            CrossfadeTransition.Factory(durationMillis).create(target, result)
        } else {
            Transition.Factory.NONE.create(target, result)
        }
    }

    override fun equals(other: Any?): Boolean = other is NetworkCrossfade && other.durationMillis == durationMillis

    override fun hashCode(): Int = durationMillis
}
