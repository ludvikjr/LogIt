package com.logit.app.video

import kotlin.test.Test
import kotlin.test.assertEquals

/** How a saved video is listed (010 Edge Cases; Figma 425:16470, 395:16236). */
class VideoRowStateTest {
    private fun video(status: String, available: Boolean) = Video("v1", 2, 41, status, available)

    @Test
    fun anUploadedVideoCanBePlayed() = assertEquals(VideoRowState.PLAYABLE, VideoRules.rowState(video("UPLOADED", available = true)))

    @Test
    fun aVideoStillUploadingIsNotShownAsDeleted() = assertEquals(VideoRowState.UPLOADING, VideoRules.rowState(video("PENDING", available = false)))

    @Test
    fun aDeletedVideoIsNoLongerAvailable() = assertEquals(VideoRowState.UNAVAILABLE, VideoRules.rowState(video("UPLOADED", available = false)))
}
