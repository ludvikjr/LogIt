@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.logit.app.video

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitViewController
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.AVFoundation.AVAsset
import platform.AVFoundation.AVAssetExportPreset1280x720
import platform.AVFoundation.AVAssetExportSession
import platform.AVFoundation.AVAssetExportSessionStatusCompleted
import platform.AVFoundation.AVAssetImageGenerator
import platform.AVFoundation.AVFileTypeMPEG4
import platform.AVFoundation.AVMetadataCommonIdentifierSoftware
import platform.AVFoundation.AVMetadataItemFilter
import platform.AVFoundation.AVMutableMetadataItem
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVURLAsset
import platform.AVFoundation.currentItem
import platform.AVFoundation.currentTime
import platform.AVFoundation.duration
import platform.AVFoundation.metadata
import platform.AVFoundation.metadataItemFilter
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.rate
import platform.AVFoundation.seekToTime
import platform.AVKit.AVPlayerViewController
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMake
import platform.CoreMedia.CMTimeMakeWithSeconds
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUUID
import platform.Foundation.create
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerCameraCaptureMode
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerMediaURL
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.posix.memcpy
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val MOVIE = "public.movie"

/** PHPicker (videos only) and the camera limited to 3 minutes (010 research R2). */
@Composable
actual fun rememberVideoPicker(onPicked: (PickedVideo?) -> Unit): VideoPicker {
    val deliver by rememberUpdatedState(onPicked)
    return remember { IosVideoPicker { deliver(it) } }
}

private class IosVideoPicker(private val deliver: (PickedVideo?) -> Unit) : VideoPicker {
    private val galleryDelegate = object : NSObject(), PHPickerViewControllerDelegateProtocol {
        override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
            picker.dismissViewControllerAnimated(true, null)
            val result = didFinishPicking.firstOrNull() as? PHPickerResult ?: return deliver(null)
            result.itemProvider.loadFileRepresentationForTypeIdentifier(MOVIE) { url, _ ->
                // The file is deleted when this block returns, so it is copied first.
                val copy = url?.let { copyToTemp(it) }
                dispatch_async(dispatch_get_main_queue()) { deliver(copy?.let(::picked)) }
            }
        }
    }

    private val cameraDelegate = object : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {
        override fun imagePickerController(picker: UIImagePickerController, didFinishPickingMediaWithInfo: Map<Any?, *>) {
            picker.dismissViewControllerAnimated(true, null)
            deliver((didFinishPickingMediaWithInfo[UIImagePickerControllerMediaURL] as? NSURL)?.let(::picked))
        }

        override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
            picker.dismissViewControllerAnimated(true, null)
            deliver(null)
        }
    }

    override fun pickFromGallery() {
        val config = PHPickerConfiguration().apply { filter = PHPickerFilter.videosFilter; selectionLimit = 1 }
        val picker = PHPickerViewController(config).apply { delegate = galleryDelegate }
        top()?.presentViewController(picker, true, null)
    }

    override fun record() {
        val source = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
        if (!UIImagePickerController.isSourceTypeAvailable(source)) return deliver(null)
        val picker = UIImagePickerController().apply {
            sourceType = source
            mediaTypes = listOf(MOVIE)
            cameraCaptureMode = UIImagePickerControllerCameraCaptureMode.UIImagePickerControllerCameraCaptureModeVideo
            videoMaximumDuration = VideoRules.MAX_SECONDS.toDouble()
            delegate = cameraDelegate
        }
        top()?.presentViewController(picker, true, null)
    }

    private fun picked(url: NSURL): PickedVideo? {
        val seconds = CMTimeGetSeconds(AVURLAsset(url, null).duration)
        if (seconds.isNaN() || seconds <= 0.0) return null
        return PickedVideo(url.absoluteString ?: return null, kotlin.math.ceil(seconds).toInt().coerceAtLeast(1))
    }
}

private fun top(): UIViewController? {
    var vc = UIApplication.sharedApplication.keyWindow?.rootViewController
    while (vc?.presentedViewController != null) vc = vc.presentedViewController
    return vc
}

private fun copyToTemp(url: NSURL): NSURL? {
    val target = NSURL.fileURLWithPath(NSTemporaryDirectory() + NSUUID().UUIDString + "." + (url.pathExtension ?: "mov"))
    return if (NSFileManager.defaultManager.copyItemAtURL(url, target, null)) target else null
}

/**
 * AVAssetExportSession with the 1280×720 preset to MP4 and a JPEG of the first frame (research R2).
 * The export copies no metadata of the recording, above all not its location (FR-024).
 */
class IosVideoReducer : VideoReducer {
    override suspend fun reduce(source: String): LocalVideo {
        val input = NSURL.URLWithString(source) ?: error("Invalid video")
        val asset = AVURLAsset(input, null)
        val output = NSURL.fileURLWithPath(NSTemporaryDirectory() + NSUUID().UUIDString + ".mp4")
        export(asset, output)
        val reduced = AVURLAsset(output, null)
        val seconds = CMTimeGetSeconds(reduced.duration)
        return LocalVideo(output.path!!, thumbnail(reduced), kotlin.math.ceil(seconds).toInt().coerceAtLeast(1))
    }

    private suspend fun export(asset: AVAsset, output: NSURL) = suspendCancellableCoroutine { cont ->
        val session = AVAssetExportSession(asset, AVAssetExportPreset1280x720) ?: return@suspendCancellableCoroutine cont.resumeWithException(IllegalStateException("No export"))
        session.outputURL = output
        session.outputFileType = AVFileTypeMPEG4
        session.shouldOptimizeForNetworkUse = true
        // Without these the export writes the recording's location as `loci` boxes into the MP4.
        session.metadataItemFilter = AVMetadataItemFilter.metadataItemFilterForSharing()
        session.metadata = listOf(AVMutableMetadataItem().apply { setIdentifier(AVMetadataCommonIdentifierSoftware); setValue(NSString.create(string = "LogIt")) })
        session.exportAsynchronouslyWithCompletionHandler {
            if (session.status == AVAssetExportSessionStatusCompleted) cont.resume(Unit)
            else cont.resumeWithException(IllegalStateException("Export failed"))
        }
        cont.invokeOnCancellation { session.cancelExport() }
    }

    private fun thumbnail(asset: AVAsset): ByteArray {
        val generator = AVAssetImageGenerator(asset).apply { appliesPreferredTrackTransform = true }
        val image = generator.copyCGImageAtTime(CMTimeMake(0, 600), null, null) ?: return ByteArray(0)
        val data: NSData = UIImageJPEGRepresentation(UIImage.imageWithCGImage(image), 0.75) ?: return ByteArray(0)
        return ByteArray(data.length.toInt()).apply { usePinned { memcpy(it.addressOf(0), data.bytes, data.length) } }
    }
}

private class AvPlayerState(val player: AVPlayer) : VideoPlayerState {
    override var playing by mutableStateOf(false)
    override var positionMs by mutableLongStateOf(0L)
    override var durationMs by mutableLongStateOf(0L)

    override fun toggle() {
        if (player.rate > 0f) {
            player.pause()
        } else {
            if (durationMs > 0 && positionMs >= durationMs - 100) seekTo(0)
            player.play()
        }
    }

    override fun seekTo(positionMs: Long) = player.seekToTime(CMTimeMakeWithSeconds(positionMs / 1000.0, 600))
}

@Composable
actual fun rememberVideoPlayerState(url: String): VideoPlayerState {
    val state = remember(url) { AvPlayerState(AVPlayer(uRL = NSURL.URLWithString(url)!!)) }
    DisposableEffect(state) { onDispose { state.player.pause() } }
    LaunchedEffect(state) {
        while (true) {
            state.playing = state.player.rate > 0f
            state.positionMs = (CMTimeGetSeconds(state.player.currentTime()) * 1000).toLong().coerceAtLeast(0)
            val total = state.player.currentItem?.let { CMTimeGetSeconds(it.duration) } ?: 0.0
            state.durationMs = if (total.isNaN()) 0 else (total * 1000).toLong()
            delay(200)
        }
    }
    return state
}

@Composable
actual fun VideoSurface(state: VideoPlayerState, modifier: Modifier) {
    val player = (state as AvPlayerState).player
    UIKitViewController(
        factory = { AVPlayerViewController().apply { this.player = player; showsPlaybackControls = false } },
        modifier = modifier,
    )
}
