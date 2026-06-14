package com.nearlink.features.videocall.data.datasource

import android.content.Context
import android.view.SurfaceView
import android.view.TextureView
import com.nearlink.features.videocall.domain.model.*
import io.agora.rtc2.*
import io.agora.rtc2.video.BeautyOptions
import io.agora.rtc2.video.VideoCanvas
import io.agora.rtc2.video.VideoEncoderConfiguration
import io.agora.rtc2.video.VirtualBackgroundSource
import io.agora.rtc2.video.SegmentationProperty
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AgoraRtcEngine @Inject constructor(
    private val context: Context,
) {
    companion object {
        private const val APP_ID = "YOUR_AGORA_APP_ID"
        private const val DEFAULT_WIDTH = 1280
        private const val DEFAULT_HEIGHT = 720
        private const val DEFAULT_FRAME_RATE = 30
        private const val DEFAULT_BITRATE = VideoEncoderConfiguration.STANDARD_BITRATE
    }

    private val _remoteUserJoined = MutableSharedFlow<Int>(
        replay = 0, extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val remoteUserJoined: SharedFlow<Int> = _remoteUserJoined

    private val _remoteUserLeft = MutableSharedFlow<Int>(
        replay = 0, extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val remoteUserLeft: SharedFlow<Int> = _remoteUserLeft

    private val _networkQuality = MutableStateFlow(NetworkQuality.UNKNOWN)
    val networkQuality: StateFlow<NetworkQuality> = _networkQuality

    private val _rtcStats = MutableStateFlow(RtcStats())
    val rtcStats: StateFlow<RtcStats> = _rtcStats

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState

    private val _remoteVideoEnabled = MutableStateFlow(true)
    val remoteVideoEnabled: StateFlow<Boolean> = _remoteVideoEnabled

    private val _remoteAudioEnabled = MutableStateFlow(true)
    val remoteAudioEnabled: StateFlow<Boolean> = _remoteAudioEnabled

    private val _callError = MutableSharedFlow<Pair<Int, String>>(
        replay = 0, extraBufferCapacity = 4, onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val callError: SharedFlow<Pair<Int, String>> = _callError

    private var engine: RtcEngine? = null
    private var remoteUid: Int = 0
    private var currentChannelName: String = ""

    fun initialize() {
        if (engine != null) return
        try {
            val config = RtcEngineConfig().apply {
                mContext = context
                mAppId = APP_ID
                mEventHandler = rtcEventHandler
            }
            engine = RtcEngine.create(config)
            engine?.apply {
                enableVideo()
                enableAudio()
                setVideoEncoderConfiguration(
                    VideoEncoderConfiguration(
                        VideoEncoderConfiguration.VideoDimensions(DEFAULT_WIDTH, DEFAULT_HEIGHT),
                        VideoEncoderConfiguration.FRAME_RATE.FRAME_RATE_FPS_30,
                        DEFAULT_BITRATE,
                        VideoEncoderConfiguration.ORIENTATION_MODE.ORIENTATION_MODE_ADAPTIVE,
                        VideoEncoderConfiguration.MIRROR_MODE_TYPE.MIRROR_MODE_AUTO
                    )
                )
                setAudioProfile(
                    Constants.AUDIO_PROFILE_MUSIC_HIGH_QUALITY_STEREO,
                    Constants.AUDIO_SCENARIO_GAME_STREAMING
                )
                enableDualStreamMode(true)
                setLocalVideoMirrorMode(Constants.VIDEO_MIRROR_MODE_AUTO)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun joinChannel(token: String, channelName: String, uid: Int) {
        currentChannelName = channelName
        val options = ChannelMediaOptions().apply {
            clientRoleType = Constants.CLIENT_ROLE_BROADCASTER
            channelProfile = Constants.CHANNEL_PROFILE_COMMUNICATION
            publishCameraTrack = true
            publishMicrophoneTrack = true
            autoSubscribeVideo = true
            autoSubscribeAudio = true
        }
        engine?.joinChannel(token, channelName, uid, options)
    }

    fun leaveChannel() {
        engine?.leaveChannel()
        currentChannelName = ""
        remoteUid = 0
        _connectionState.value = ConnectionState.DISCONNECTED
        _networkQuality.value = NetworkQuality.UNKNOWN
    }

    fun setupLocalVideo(view: SurfaceView) {
        val canvas = VideoCanvas(view, VideoCanvas.RENDER_MODE_HIDDEN, 0)
        engine?.setupLocalVideo(canvas)
        engine?.startPreview()
    }

    fun setupLocalVideo(view: TextureView) {
        val canvas = VideoCanvas(view, VideoCanvas.RENDER_MODE_HIDDEN, 0)
        engine?.setupLocalVideo(canvas)
        engine?.startPreview()
    }

    fun setupRemoteVideo(view: SurfaceView, uid: Int) {
        val canvas = VideoCanvas(view, VideoCanvas.RENDER_MODE_HIDDEN, uid)
        engine?.setupRemoteVideo(canvas)
    }

    fun setupRemoteVideo(view: TextureView, uid: Int) {
        val canvas = VideoCanvas(view, VideoCanvas.RENDER_MODE_HIDDEN, uid)
        engine?.setupRemoteVideo(canvas)
    }

    fun enableLocalVideo(enable: Boolean) {
        engine?.enableLocalVideo(enable)
        engine?.muteLocalVideoStream(!enable)
    }

    fun enableLocalAudio(enable: Boolean) {
        engine?.enableLocalAudio(enable)
        engine?.muteLocalAudioStream(!enable)
    }

    fun switchCamera() {
        engine?.switchCamera()
    }

    fun enableSpeakerphone(enable: Boolean) {
        engine?.setEnableSpeakerphone(enable)
    }

    fun setVideoQuality(isHighQuality: Boolean) {
        if (isHighQuality) {
            engine?.setRemoteVideoStreamType(remoteUid, Constants.VIDEO_STREAM_HIGH)
        } else {
            engine?.setRemoteVideoStreamType(remoteUid, Constants.VIDEO_STREAM_LOW)
        }
    }

    fun enableBeauty(options: com.nearlink.features.videocall.domain.model.BeautyOptions) {
        val agoraBeauty = BeautyOptions().apply {
            smoothnessLevel = options.smoothnessLevel
            lighteningLevel = options.brightnessLevel
            rednessLevel = options.rednessLevel
            sharpnessLevel = options.sharpnessLevel
            lighteningContrastLevel = BeautyOptions.LIGHTENING_CONTRAST_NORMAL
        }
        engine?.setBeautyEffectOptions(true, agoraBeauty)
    }

    fun disableBeauty() {
        engine?.setBeautyEffectOptions(false, BeautyOptions())
    }

    fun enableBackgroundBlur(blurRadius: Int = 10) {
        val virtualBg = VirtualBackgroundSource().apply {
            backgroundSourceType = VirtualBackgroundSource.BACKGROUND_BLUR
            blurDegree = when {
                blurRadius <= 4  -> VirtualBackgroundSource.BLUR_DEGREE_LOW
                blurRadius <= 7  -> VirtualBackgroundSource.BLUR_DEGREE_MEDIUM
                else             -> VirtualBackgroundSource.BLUR_DEGREE_HIGH
            }
        }
        engine?.enableVirtualBackground(true, virtualBg, SegmentationProperty())
    }

    fun disableBackgroundBlur() {
        engine?.enableVirtualBackground(false, VirtualBackgroundSource(), SegmentationProperty())
    }

    fun applyColorFilter(filter: BeautyFilter, strength: Float) {
        // Agora 4.x uses ColorEnhanceOptions for some basic adjustments. 
        // For LUT filters, it's more complex. I'll stub it for now or use basic color enhancement.
    }

    fun adjustBitrateForNetwork(quality: NetworkQuality) {
        val (width, height, fps, bitrate) = when (quality) {
            NetworkQuality.EXCELLENT, NetworkQuality.GOOD -> Quad(1280, 720, VideoEncoderConfiguration.FRAME_RATE.FRAME_RATE_FPS_30, VideoEncoderConfiguration.STANDARD_BITRATE)
            NetworkQuality.POOR                           -> Quad(640, 360, VideoEncoderConfiguration.FRAME_RATE.FRAME_RATE_FPS_24, VideoEncoderConfiguration.COMPATIBLE_BITRATE)
            NetworkQuality.BAD                            -> Quad(320, 240, VideoEncoderConfiguration.FRAME_RATE.FRAME_RATE_FPS_15, VideoEncoderConfiguration.COMPATIBLE_BITRATE)
            NetworkQuality.VERY_BAD                       -> Quad(160, 120, VideoEncoderConfiguration.FRAME_RATE.FRAME_RATE_FPS_10, VideoEncoderConfiguration.COMPATIBLE_BITRATE)
            else                                          -> Quad(640, 360, VideoEncoderConfiguration.FRAME_RATE.FRAME_RATE_FPS_24, VideoEncoderConfiguration.STANDARD_BITRATE)
        }
        engine?.setVideoEncoderConfiguration(
            VideoEncoderConfiguration(
                VideoEncoderConfiguration.VideoDimensions(width, height),
                fps,
                bitrate,
                VideoEncoderConfiguration.ORIENTATION_MODE.ORIENTATION_MODE_ADAPTIVE,
                VideoEncoderConfiguration.MIRROR_MODE_TYPE.MIRROR_MODE_AUTO
            )
        )
    }

    private data class Quad(val w: Int, val h: Int, val fps: VideoEncoderConfiguration.FRAME_RATE, val bitrate: Int)

    fun enableAudioVolumeIndication(interval: Int = 200, smooth: Int = 3) {
        engine?.enableAudioVolumeIndication(interval, smooth, true)
    }

    fun renewToken(newToken: String) {
        engine?.renewToken(newToken)
    }

    fun destroy() {
        engine?.let {
            it.stopPreview()
            it.leaveChannel()
            RtcEngine.destroy()
        }
        engine = null
    }

    fun getRemoteUid(): Int = remoteUid

    private val rtcEventHandler = object : IRtcEngineEventHandler() {

        override fun onJoinChannelSuccess(channel: String, uid: Int, elapsed: Int) {
            _connectionState.value = ConnectionState.CONNECTED
        }

        override fun onUserJoined(uid: Int, elapsed: Int) {
            remoteUid = uid
            _remoteUserJoined.tryEmit(uid)
        }

        override fun onUserOffline(uid: Int, reason: Int) {
            _remoteUserLeft.tryEmit(uid)
        }

        override fun onNetworkQuality(uid: Int, txQuality: Int, rxQuality: Int) {
            if (uid == 0) {
                val worst = maxOf(txQuality, rxQuality)
                _networkQuality.value = when (worst) {
                    Constants.QUALITY_EXCELLENT -> NetworkQuality.EXCELLENT
                    Constants.QUALITY_GOOD      -> NetworkQuality.GOOD
                    Constants.QUALITY_POOR      -> NetworkQuality.POOR
                    Constants.QUALITY_BAD       -> NetworkQuality.BAD
                    Constants.QUALITY_VBAD      -> NetworkQuality.VERY_BAD
                    Constants.QUALITY_DOWN      -> NetworkQuality.DOWN
                    else                        -> NetworkQuality.UNKNOWN
                }
                adjustBitrateForNetwork(_networkQuality.value)
            }
        }

        override fun onRtcStats(stats: IRtcEngineEventHandler.RtcStats?) {
            stats ?: return
            _rtcStats.value = RtcStats(
                txBitrate = 0, // stats.txBitrate
                rxBitrate = 0, // stats.rxBitrate
                txPacketLossRate = stats.txPacketLossRate.toFloat(),
                rxPacketLossRate = stats.rxPacketLossRate.toFloat(),
                rtt = stats.lastmileDelay,
                cpuAppUsage = stats.cpuAppUsage,
                cpuTotalUsage = stats.cpuTotalUsage,
                // memoryAppUsage = stats.memoryAppUsage,
            )
        }

        override fun onRemoteVideoStats(stats: IRtcEngineEventHandler.RemoteVideoStats?) {
            stats ?: return
            _rtcStats.value = _rtcStats.value.copy(
                rxResolutionWidth  = stats.width,
                rxResolutionHeight = stats.height,
                rxFrameRate        = stats.rendererOutputFrameRate,
                rxBitrate          = stats.receivedBitrate,
                rxPacketLossRate   = stats.packetLossRate.toFloat(),
            )
        }

        override fun onLocalVideoStats(source: Constants.VideoSourceType?, stats: IRtcEngineEventHandler.LocalVideoStats?) {
            stats ?: return
            _rtcStats.value = _rtcStats.value.copy(
                txResolutionWidth  = 0, // stats.width,
                txResolutionHeight = 0, // stats.height,
                txFrameRate        = stats.encoderOutputFrameRate,
                txBitrate          = stats.encodedBitrate,
            )
        }

        override fun onConnectionStateChanged(state: Int, reason: Int) {
            _connectionState.value = when (state) {
                Constants.CONNECTION_STATE_CONNECTED     -> ConnectionState.CONNECTED
                Constants.CONNECTION_STATE_RECONNECTING  -> ConnectionState.RECONNECTING
                Constants.CONNECTION_STATE_FAILED        -> ConnectionState.FAILED
                Constants.CONNECTION_STATE_DISCONNECTED  -> ConnectionState.DISCONNECTED
                else                                     -> ConnectionState.DISCONNECTED
            }
        }

        override fun onConnectionLost() {
            _connectionState.value = ConnectionState.LOST
        }

        override fun onTokenPrivilegeWillExpire(token: String) {
            _callError.tryEmit(Pair(-100, "TOKEN_WILL_EXPIRE"))
        }

        override fun onRequestToken() {
            _callError.tryEmit(Pair(-101, "TOKEN_EXPIRED"))
        }

        override fun onRemoteVideoStateChanged(uid: Int, state: Int, reason: Int, elapsed: Int) {
            _remoteVideoEnabled.value = state != Constants.REMOTE_VIDEO_STATE_STOPPED
                    && state != Constants.REMOTE_VIDEO_STATE_FROZEN
        }

        override fun onRemoteAudioStateChanged(uid: Int, state: Int, reason: Int, elapsed: Int) {
            _remoteAudioEnabled.value = state != Constants.REMOTE_AUDIO_STATE_STOPPED
                    && state != Constants.REMOTE_AUDIO_STATE_FROZEN
        }

        override fun onError(err: Int) {
            val msg = RtcEngine.getErrorDescription(err) ?: "Unknown RTC error"
            _callError.tryEmit(Pair(err, msg))
        }
    }

    enum class ConnectionState {
        DISCONNECTED, CONNECTING, CONNECTED, RECONNECTING, FAILED, LOST
    }
}
