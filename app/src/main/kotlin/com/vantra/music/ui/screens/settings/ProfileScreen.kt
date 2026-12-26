// ProfileScreen.kt
//
// The Vantra page. A dark header holds the profile ID card over a dot grid, with a giant VANTRA
// column sliding up the right edge. Pull the header down and it fills the screen, the card flips to
// a scratch-off barcode, and scratching it opens the month's recap (ui/screens/recap) - which hands
// back to this header when it's done. Below: listening time (into Stats), version, settings.

package com.vantra.music.ui.screens.settings

import com.vantra.music.ui.component.warmGlass
import com.vantra.music.ui.component.BlurEffectCache
import com.vantra.music.ui.component.rememberDeviceTilt
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.vantra.music.BuildConfig
import com.vantra.music.LocalAppContentObscured
import com.vantra.music.LocalDatabase
import com.vantra.music.R
import com.vantra.music.constants.InnerTubeCookieKey
import com.vantra.music.constants.ProfileCardNumberKey
import com.vantra.music.constants.ProfileJoinedEpochDayKey
import com.vantra.music.constants.ProfilePicUriKey
import com.vantra.music.constants.UsernameKey
import com.vantra.music.ui.component.BlurDirection
import com.vantra.music.ui.component.GlassState
import com.vantra.music.ui.component.HomeContentInset
import com.vantra.music.ui.component.LocalZoomOutOverlayState
import com.vantra.music.ui.component.OdometerNumber
import com.vantra.music.ui.component.ProgressiveGlassBackground
import com.vantra.music.ui.component.glassRoot
import com.vantra.music.ui.screens.profile.ProfileMorphHost
import com.vantra.music.ui.screens.profile.rememberProfileMorphState
import com.vantra.music.ui.screens.profile.zoomsAwayFor
import com.vantra.music.ui.screens.recap.DateLong
import com.vantra.music.ui.screens.recap.Emphasized
import com.vantra.music.ui.screens.recap.GiantTextState
import com.vantra.music.ui.screens.recap.HeaderDots
import com.vantra.music.ui.screens.recap.HeaderGrey
import com.vantra.music.ui.screens.recap.HeaderText
import com.vantra.music.ui.screens.recap.IdCardBack
import com.vantra.music.ui.screens.recap.RecapAnchors
import com.vantra.music.ui.screens.recap.RecapAvailability
import com.vantra.music.ui.screens.recap.RecapRepository
import com.vantra.music.ui.screens.recap.RecapStoryData
import com.vantra.music.ui.screens.recap.RecapStoryHost
import com.vantra.music.ui.screens.recap.ScanVerdict
import com.vantra.music.ui.screens.recap.ScratchState
import com.vantra.music.ui.screens.recap.StoryDark
import com.vantra.music.ui.screens.recap.StoryDots
import com.vantra.music.ui.screens.recap.StoryTextDark
import com.vantra.music.ui.screens.recap.easeOutCubic
import com.vantra.music.ui.screens.recap.giantText
import com.vantra.music.ui.screens.recap.go
import com.vantra.music.ui.screens.recap.lerpF
import com.vantra.music.ui.screens.recap.recapBarcodeCaption
import com.vantra.music.ui.screens.recap.recapBarcodePayload
import com.vantra.music.ui.screens.recap.recapDots
import com.vantra.music.ui.screens.recap.rememberRecapTime
import com.vantra.music.ui.screens.settings.devspace.DevAvatar
import com.vantra.music.ui.screens.settings.devspace.DevPeople
import com.vantra.music.ui.screens.settings.devspace.openDevUrl
import com.vantra.music.ui.screens.setup.onboarding.IdCardAspect
import com.vantra.music.ui.screens.setup.onboarding.ProfileIdCard
import com.vantra.music.ui.screens.update.rememberUpdateState
import com.vantra.music.ui.screens.update.showAboutSheet
import com.vantra.music.ui.screens.update.showUpdateSheet
import com.vantra.music.ui.theme.InterFontFamily
import com.vantra.music.ui.utils.stableSystemBars
import com.vantra.music.utils.rememberPreference
import com.vantra.music.viewmodels.UserProfileViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun ProfileScreen(navController: NavController) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val scope = rememberCoroutineScope()
    val zoomOutState = LocalZoomOutOverlayState.current
    val updateState by rememberUpdateState()
    val (localUsername, setUsername) = rememberPreference(UsernameKey, "")
    val (innerTubeCookie) = rememberPreference(InnerTubeCookieKey, "")
    val (profilePicUri, setProfilePic) = rememberPreference(ProfilePicUriKey, "")
    val (cardNumberPref, setCardNumber) = rememberPreference(ProfileCardNumberKey, "")
    val (joinedEpochDay, setJoinedEpochDay) = rememberPreference(ProfileJoinedEpochDayKey, -1L)
    val (forceRecap) = rememberPreference(com.vantra.music.constants.ForceMonthlyRecapKey, false)

    var liveAccountName by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(innerTubeCookie) {
        if (innerTubeCookie.isBlank()) {
            liveAccountName = null
            return@LaunchedEffect
        }
        com.music.innertube.YouTube.cookie = innerTubeCookie
        com.music.innertube.YouTube.accountInfo().onSuccess { liveAccountName = it.name }
    }
    val accountName = localUsername.ifBlank { liveAccountName.orEmpty() }
    val totalListeningMs by database.totalListeningTimeMs().collectAsState(initial = 0L)
    val listeningDays by database.listeningDays().collectAsState(initial = emptyList())
    val streakView = rememberStreakView(listeningDays)
    LaunchedEffect(cardNumberPref, joinedEpochDay) {
        if (cardNumberPref.isBlank()) setCardNumber((10_000_000_000L + Random.nextLong(89_999_999_999L)).toString())
        if (joinedEpochDay < 0L) setJoinedEpochDay((RecapRepository.firstPlayDate(database) ?: LocalDate.now()).toEpochDay())
    }
    val cardNumber = cardNumberPref.ifBlank { "00000000000" }
    val joinedDate = if (joinedEpochDay >= 0L) LocalDate.ofEpochDay(joinedEpochDay) else LocalDate.now()
    val joinedText = "Bergabung " + joinedDate.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale("id")))
    val photo: Any? = profilePicUri.takeIf { it.isNotBlank() }?.let { if (it.contains("://")) it else "file://$it" }

    var editing by remember { mutableStateOf(false) }
    var recapOpen by remember { mutableStateOf(false) }
    var recapLines by remember { mutableStateOf<List<String>?>(null) }
    var recapStats by remember { mutableStateOf<com.vantra.music.ui.screens.recap.ListeningStats?>(null) }
    val liked by database.likedSongsByCreateDateAsc().collectAsState(initial = emptyList())
    LaunchedEffect(recapOpen) {
        if (!recapOpen) return@LaunchedEffect
        val ready = RecapRepository.recapFor(database, LocalDate.now(), force = forceRecap) as? RecapAvailability.Ready
        recapStats = ready?.stats
        recapLines = ready?.stats?.let {
            listOf("${it.totalMs / 60_000} menit", "${it.plays} kali diputar", "${it.songCount} lagu", "${it.artistCount} artis")
        }
    }
    val pickPhoto = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) scope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val file = java.io.File(context.filesDir, "profile_pic_${System.currentTimeMillis()}.jpg")
            runCatching {
                context.contentResolver.openInputStream(uri)!!.use { input -> file.outputStream().use { input.copyTo(it) } }
                setProfilePic(file.absolutePath)
            }
        }
    }

    val openDevSpaceAt: (Int) -> Unit = { person ->
        zoomOutState.dismissAll()
        navController.navigate("developer_space?person=$person")
    }
    val available = updateState as? com.vantra.music.core.updater.UpdateState.Available
    ProfileHome(
        name = accountName,
        photo = photo,
        cardNumber = cardNumber,
        joinedText = joinedText,
        totalMs = totalListeningMs,
        streak = streakView.info,
        onRecover = streakView.onRecover,
        updateAvailable = available != null,
        onEdit = { editing = true },
        onRecap = { recapOpen = true },
        onStats = { navController.navigate("stats") },
        onVersion = {
            if (available != null) zoomOutState.showUpdateSheet(available, onOpenDevSpace = openDevSpaceAt)
            else zoomOutState.showAboutSheet(onOpenDevSpace = openDevSpaceAt)
        },
        onDeveloper = { navController.navigate("developer_space") },
        onSettings = { navController.navigate("vantra_settings") },
    )
    if (editing) EditProfileDialog(
        name = accountName,
        number = cardNumber,
        onPickPhoto = {
            pickPhoto.launch(
                androidx.activity.result.PickVisualMediaRequest(
                    androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly,
                ),
            )
        },
        onSave = { newName, newNumber ->
            setUsername(newName)
            if (newNumber.isNotBlank()) setCardNumber(newNumber)
            editing = false
        },
        onDismiss = { editing = false },
    )
    if (recapOpen) {
        // most played first, then liked songs
        val covers = (recapStats?.topSongs.orEmpty().mapNotNull { it.thumbnailUrl } + liked.mapNotNull { it.song.thumbnailUrl })
            .distinct().take(20)
        ScratchRecapDialog(recapLines, recapStats, accountName, totalListeningMs, covers) { recapOpen = false }
    }
}

@Composable
internal fun figureSp(dp: Float): TextUnit = with(LocalDensity.current) { dp.dp.toSp() }
