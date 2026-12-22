package com.vitta.app

import com.vitta.app.data.remote.avatarSampleSize
import org.junit.Assert.assertEquals
import org.junit.Test

class AvatarSampleSizeTest {
    @Test
    fun smallImageIsNotSampled() {
        assertEquals(1, avatarSampleSize(300, 200, 512))
    }

    @Test
    fun cameraPhotoIsSampledByFour() {
        assertEquals(4, avatarSampleSize(4000, 3000, 512))
        assertEquals(4, avatarSampleSize(3000, 4000, 512))
    }

    @Test
    fun veryElongatedImageFollowsLongestSide() {
        assertEquals(32, avatarSampleSize(100, 20000, 512))
    }
}
