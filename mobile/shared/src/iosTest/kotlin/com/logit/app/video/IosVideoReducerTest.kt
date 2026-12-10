@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.logit.app.video

import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.value
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.AVFoundation.AVAssetWriter
import platform.AVFoundation.AVAssetWriterInput
import platform.AVFoundation.AVAssetWriterInputPixelBufferAdaptor
import platform.AVFoundation.AVFileTypeQuickTimeMovie
import platform.AVFoundation.AVMediaTypeVideo
import platform.AVFoundation.AVMetadataIdentifierQuickTimeMetadataLocationISO6709
import platform.AVFoundation.AVMetadataIdentifierQuickTimeUserDataLocationISO6709
import platform.AVFoundation.AVMetadataItem
import platform.AVFoundation.AVMutableMetadataItem
import platform.AVFoundation.AVURLAsset
import platform.AVFoundation.AVVideoCodecKey
import platform.AVFoundation.AVVideoCodecTypeH264
import platform.AVFoundation.AVVideoHeightKey
import platform.AVFoundation.AVVideoWidthKey
import platform.AVFoundation.metadata
import platform.AVFoundation.stringValue
import platform.CoreMedia.CMTimeMake
import platform.CoreVideo.CVPixelBufferCreate
import platform.CoreVideo.CVPixelBufferRefVar
import platform.CoreVideo.CVPixelBufferRelease
import platform.CoreVideo.kCVPixelFormatType_32BGRA
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.create
import platform.posix.usleep
import kotlin.coroutines.resume
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The reduced video carries no location of the recording (010 FR-024, SC-005). */
class IosVideoReducerTest {

    @Test
    fun reducedVideoHasNoLocation(): Unit = runBlocking {
        val source = movieWithLocation()
        assertTrue(source.locations().isNotEmpty(), "the test movie must carry a location")

        val reduced = IosVideoReducer().reduce(source.absoluteString!!)
        val output = NSURL.fileURLWithPath(reduced.path)

        assertEquals(emptyList(), output.locations())
        assertTrue(reduced.thumbnail.isNotEmpty())
        NSFileManager.defaultManager.removeItemAtURL(source, null)
        NSFileManager.defaultManager.removeItemAtURL(output, null)
    }

    private fun NSURL.locations(): List<String> = AVURLAsset(this, null).metadata
        .filterIsInstance<AVMetadataItem>()
        .filter { it.identifier.orEmpty().contains("loci") || it.identifier.orEmpty().contains("ISO6709") || it.identifier.orEmpty().contains("xyz") }
        .map { "${it.identifier}=${it.stringValue}" }

    /** A 1 s 640×360 H.264 movie with the location as an iPhone (mdta key) and an Android camera (©xyz) store it. */
    private suspend fun movieWithLocation(): NSURL {
        val url = NSURL.fileURLWithPath(NSTemporaryDirectory() + NSUUID().UUIDString + ".mov")
        val writer = AVAssetWriter(url, AVFileTypeQuickTimeMovie, null)
        val settings = mapOf<Any?, Any?>(AVVideoCodecKey to AVVideoCodecTypeH264, AVVideoWidthKey to WIDTH, AVVideoHeightKey to HEIGHT)
        val input = AVAssetWriterInput(AVMediaTypeVideo, settings).apply { expectsMediaDataInRealTime = false }
        val adaptor = AVAssetWriterInputPixelBufferAdaptor(input, null)
        writer.addInput(input)
        writer.metadata = listOf(
            location(AVMetadataIdentifierQuickTimeMetadataLocationISO6709, "+50.0755+014.4378+200.000/"),
            location(AVMetadataIdentifierQuickTimeUserDataLocationISO6709, "+50.0755+014.4378/"),
        )
        writer.startWriting()
        writer.startSessionAtSourceTime(CMTimeMake(0, FPS))
        memScoped {
            repeat(FPS) { frame ->
                while (!input.readyForMoreMediaData) usleep(1000u)
                val buffer = alloc<CVPixelBufferRefVar>()
                CVPixelBufferCreate(null, WIDTH.toULong(), HEIGHT.toULong(), kCVPixelFormatType_32BGRA, null, buffer.ptr)
                adaptor.appendPixelBuffer(buffer.value, CMTimeMake(frame.toLong(), FPS))
                CVPixelBufferRelease(buffer.value)
            }
        }
        input.markAsFinished()
        suspendCancellableCoroutine { cont -> writer.finishWritingWithCompletionHandler { cont.resume(Unit) } }
        return url
    }

    private fun location(id: String?, value: String) = AVMutableMetadataItem().apply {
        setIdentifier(id)
        setValue(NSString.create(string = value))
    }

    private companion object {
        const val WIDTH = 640
        const val HEIGHT = 360
        const val FPS = 30
    }
}
