package com.abdulrahman.qurancontinuous.ui.screens

import android.app.Activity
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.text.LineBreaker
import android.os.Build
import android.text.Layout
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.util.LruCache
import android.util.TypedValue
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.abdulrahman.qurancontinuous.R
import com.abdulrahman.qurancontinuous.data.model.AppSettings
import com.abdulrahman.qurancontinuous.data.model.AyahData
import com.abdulrahman.qurancontinuous.data.model.SurahInfo
import com.abdulrahman.qurancontinuous.ui.components.SettingsBottomSheet
import com.abdulrahman.qurancontinuous.ui.components.SurahIndexBottomSheet
import com.abdulrahman.qurancontinuous.ui.components.TafsirBottomSheet
import com.abdulrahman.qurancontinuous.ui.theme.MonochromePalette
import com.abdulrahman.qurancontinuous.ui.theme.paletteFor
import com.abdulrahman.qurancontinuous.ui.viewmodel.QuranViewModel
import com.abdulrahman.qurancontinuous.util.ArabicTextUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

private const val BASE_SCROLL_DP_PER_SEC = 42f
private val MULTI_SPACE_REGEX = Regex("\\s+")
private val WAQF_SPACE_REGEX = Regex("\\s+([\\u06D6-\\u06DC])")
private val RUB_SPACE_REGEX = Regex("\\u06DE\\s+")

// Highlight colors matching Bismillah warm gold (#E6CE82 dark / #8F701E light) + ~12% alpha bg
private const val HIGHLIGHT_FG_DARK = 0xFFE6CE82.toInt()
private const val HIGHLIGHT_BG_DARK = 0x1FE6CE82
private const val HIGHLIGHT_FG_LIGHT = 0xFF8F701E.toInt()
private const val HIGHLIGHT_BG_LIGHT = 0x1F8F701E

private data class AyahSpanRange(
    val ayahNumber: Int,
    val start: Int,
    val end: Int
)

private data class PreparedSurahDocument(
    val surahId: Int,
    val spannable: SpannableStringBuilder,
    val ranges: List<AyahSpanRange>,
    val rangeByAyah: Map<Int, AyahSpanRange>
)

// Lightweight in-memory LruCache for last 5 opened surahs -> instant switching
private val surahDocCache = LruCache<Long, PreparedSurahDocument>(5)

private fun cacheKeyFor(surahId: Int, markerColorArgb: Int): Long {
    return (surahId.toLong() shl 32) or (markerColorArgb.toLong() and 0xFFFFFFFFL)
}

/**
 * Non-recomposition mutable bridge shared between the native ScrollView/TextView
 * and the isolated auto-scroll / highlight / save coroutines.
 */
private class ReaderRuntimeBridge {
    @Volatile var holder: SurahReaderHolder? = null
    @Volatile var preparedDoc: PreparedSurahDocument? = null
    @Volatile var isUserTouching: Boolean = false
    @Volatile var touchReleasedAtNanos: Long = 0L
    @Volatile var currentScrollY: Int = 0
    @Volatile var lastSavedScrollY: Int = -1
    @Volatile var lastScrollChangedAtMs: Long = 0L
    val readingProgress: MutableFloatState = mutableFloatStateOf(0f)
}

private class SurahReaderHolder(
    val scrollView: ScrollView,
    val rootLayout: LinearLayout,
    val surahPill: TextView,
    val leftLine: View,
    val rightLine: View,
    val bismillahView: TextView,
    val quranTextView: TextView,
    val navRow: LinearLayout,
    val prevBtn: TextView,
    val nextBtn: TextView
) {
    // Strictly tracked applied values so AndroidView.update NEVER triggers unnecessary measure/layout
    var appliedSurahId: Int = -1
    var appliedDocRef: PreparedSurahDocument? = null
    var appliedFontSizeSp: Float = -1f
    var appliedLineSpacing: Float = -1f
    var appliedTextColor: Int = 0
    var appliedBgColor: Int = 0
    var appliedBismillahColor: Int = 0
    var appliedTopInset: Int = -1
    var appliedBottomInset: Int = -1
    var appliedSideMargin: Int = -1
    var appliedPrevSurahId: Int = -2
    var appliedNextSurahId: Int = -2

    // Active in-place highlight spans (mutated directly on Spannable without setText/requestLayout)
    var highlightFgSpan: ForegroundColorSpan? = null
    var highlightBgSpan: BackgroundColorSpan? = null
    var highlightedAyahNumber: Int? = null
}

private fun buildFullSurahSpannable(
    surahId: Int,
    ayahs: List<AyahData>,
    markerColorArgb: Int
): PreparedSurahDocument {
    val key = cacheKeyFor(surahId, markerColorArgb)
    surahDocCache.get(key)?.let { return it }

    val sb = SpannableStringBuilder()
    val ranges = ArrayList<AyahSpanRange>(ayahs.size)
    val byAyah = HashMap<Int, AyahSpanRange>(ayahs.size)

    ayahs.forEachIndexed { idx, ayah ->
        val clean = ayah.text
            .replace("\uFEFF", "")
            .replace("\r", " ")
            .replace("\n", " ")
            .trim()
            .replace(MULTI_SPACE_REGEX, " ")
            .replace(WAQF_SPACE_REGEX, "\u00A0$1")
            .replace(RUB_SPACE_REGEX, "\u06DE\u00A0")

        val start = sb.length
        sb.append(clean)

        // Bind ayah end-marker to preceding word with \u00A0 so it never orphans
        val markerStart = sb.length
        sb.append("\u00A0")
        sb.append(ArabicTextUtil.toArabicIndicDigits(ayah.number))
        val markerEnd = sb.length

        sb.setSpan(
            ForegroundColorSpan(markerColorArgb),
            markerStart,
            markerEnd,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        sb.setSpan(
            RelativeSizeSpan(0.92f),
            markerStart,
            markerEnd,
            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
        )

        val range = AyahSpanRange(ayah.number, start, markerEnd)
        ranges.add(range)
        byAyah[ayah.number] = range

        if (idx < ayahs.lastIndex) {
            sb.append(" ")
        }
    }

    return PreparedSurahDocument(
        surahId = surahId,
        spannable = sb,
        ranges = ranges,
        rangeByAyah = byAyah
    ).also { surahDocCache.put(key, it) }
}

/**
 * Applies or clears the tapped-ayah highlight strictly in-place on the TextView's Spannable
 * using ONLY invalidate() — zero setText(), zero requestLayout(), zero layout thrash.
 */
private fun applyAyahHighlightInPlace(
    holder: SurahReaderHolder?,
    doc: PreparedSurahDocument?,
    ayahNumber: Int?,
    isDark: Boolean
) {
    val h = holder ?: return
    val tv = h.quranTextView
    val spannable = tv.text as? Spannable ?: return

    h.highlightFgSpan?.let { spannable.removeSpan(it) }
    h.highlightBgSpan?.let { spannable.removeSpan(it) }
    h.highlightFgSpan = null
    h.highlightBgSpan = null
    h.highlightedAyahNumber = ayahNumber

    if (ayahNumber != null && doc != null) {
        val range = doc.rangeByAyah[ayahNumber]
        if (range != null && range.start >= 0 && range.end <= spannable.length && range.start < range.end) {
            val fgSpan = ForegroundColorSpan(if (isDark) HIGHLIGHT_FG_DARK else HIGHLIGHT_FG_LIGHT)
            val bgSpan = BackgroundColorSpan(if (isDark) HIGHLIGHT_BG_DARK else HIGHLIGHT_BG_LIGHT)
            spannable.setSpan(fgSpan, range.start, range.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            spannable.setSpan(bgSpan, range.start, range.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            h.highlightFgSpan = fgSpan
            h.highlightBgSpan = bgSpan
        }
    }

    tv.invalidate()
}

@Composable
fun QuranReaderScreen(vm: QuranViewModel) {
    val contentState by vm.contentState.collectAsState()
    val isDark by vm.isDarkTheme.collectAsState()
    val palette = remember(isDark) { paletteFor(isDark) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Keep screen awake while reading / auto-scrolling; release on pause or exit
    DisposableEffect(lifecycleOwner) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                Lifecycle.Event.ON_PAUSE -> {
                    window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    vm.setAutoScrolling(false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val surah = contentState.currentSurah
    if (!contentState.isReady || surah == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
        )
        return
    }

    val bridge = remember { ReaderRuntimeBridge() }

    // Periodic debounced save of reading position without causing Compose recomposition on scroll
    LaunchedEffect(surah.id) {
        bridge.lastSavedScrollY = -1
        while (true) {
            delay(500L)
            val y = bridge.currentScrollY
            val elapsed = System.currentTimeMillis() - bridge.lastScrollChangedAtMs
            if (y != bridge.lastSavedScrollY && elapsed >= 450L) {
                bridge.lastSavedScrollY = y
                vm.saveReadingPosition(surah.id, y)
            }
        }
    }

    val topInsetPx = with(LocalDensity.current) {
        (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 62.dp).roundToPx()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        // 1. Isolated Native Quran Text Canvas (NEVER recomposes on speed/scroll/tafsir changes)
        QuranTextCanvas(
            surah = surah,
            surahs = contentState.surahs,
            ayahs = contentState.ayahs,
            restoreScrollY = contentState.restoreScrollY,
            palette = palette,
            vm = vm,
            bridge = bridge
        )

        // 2. Isolated 60fps Auto-Scroll Engine (bound ONLY to isAutoScrolling; reads speed via rememberUpdatedState)
        AutoScrollEngine(vm = vm, bridge = bridge)

        // 3. Isolated In-Place Ayah Highlight & O(1) Scroll-To-Ayah Controller
        AyahHighlightAndScrollController(
            vm = vm,
            isDark = isDark,
            topInsetPx = topInsetPx,
            bridge = bridge
        )

        // 4. Isolated Auto-Hiding Top Bar + 2dp Progress Line
        TopReaderBar(
            surah = surah,
            palette = palette,
            vm = vm,
            readingProgress = bridge.readingProgress,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // 5. Isolated Floating Auto-Scroll Speed Pill (+ / - only recomposes this tiny pill!)
        AutoScrollPill(
            palette = palette,
            vm = vm,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp)
        )
    }

    // 6. Isolated Bottom Sheets
    SettingsOverlay(vm = vm, palette = palette)
    SurahIndexOverlay(vm = vm, surahs = contentState.surahs, currentSurahId = surah.id, palette = palette)
    TafsirOverlay(vm = vm, totalAyahs = surah.ayahCount, palette = palette)
}

@Composable
private fun QuranTextCanvas(
    surah: SurahInfo,
    surahs: List<SurahInfo>,
    ayahs: List<AyahData>,
    restoreScrollY: Int?,
    palette: MonochromePalette,
    vm: QuranViewModel,
    bridge: ReaderRuntimeBridge
) {
    val fontSizeSp by vm.fontSizeSp.collectAsState()
    val lineSpacingMultiplier by vm.lineSpacingMultiplier.collectAsState()
    val density = LocalDensity.current
    val context = LocalContext.current

    // Load certified KFGQPC Uthmanic Script HAFS Typeface once
    val uthmanicTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.uthmanic_hafs)
    }

    val markerColorArgb = palette.muted.toArgb()
    val textColorArgb = palette.text.toArgb()
    val bgColorArgb = palette.background.toArgb()
    val bismillahColorArgb = palette.bismillah.toArgb()
    val surfaceColorArgb = palette.surface.toArgb()
    val borderColorArgb = palette.border.toArgb()
    val lineColorArgb = if (palette.isDark) 0xFF3E3E3E.toInt() else 0xFFC8C8C8.toInt()

    // Instant LruCache hit for last 5 surahs, otherwise build once on Dispatchers.Default
    val cachedDoc = remember(surah.id, markerColorArgb) {
        surahDocCache.get(cacheKeyFor(surah.id, markerColorArgb))
    }
    val preparedDoc by produceState<PreparedSurahDocument?>(
        initialValue = cachedDoc,
        key1 = surah.id,
        key2 = ayahs,
        key3 = markerColorArgb
    ) {
        val hit = surahDocCache.get(cacheKeyFor(surah.id, markerColorArgb))
        if (hit != null) {
            value = hit
        } else {
            value = withContext(Dispatchers.Default) {
                buildFullSurahSpannable(surah.id, ayahs, markerColorArgb)
            }
        }
    }
    bridge.preparedDoc = preparedDoc

    // Restore exact scrollY once surah document is ready
    LaunchedEffect(surah.id, preparedDoc, restoreScrollY) {
        val targetY = restoreScrollY ?: return@LaunchedEffect
        val sv = bridge.holder?.scrollView ?: return@LaunchedEffect
        if (preparedDoc == null) return@LaunchedEffect
        sv.post {
            sv.scrollTo(0, targetY.coerceAtLeast(0))
        }
        vm.consumeRestoreScrollY()
    }

    val topInsetPx = with(density) { (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 62.dp).roundToPx() }
    val bottomInsetPx = with(density) { (WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 124.dp).roundToPx() }
    val sideMarginPx = with(density) { 7.dp.roundToPx() }
    val textPadTopPx = with(density) { 10.dp.roundToPx() }
    val textPadBottomPx = with(density) { 16.dp.roundToPx() }

    val latestSurah by rememberUpdatedState(surah)
    val latestIsDark by rememberUpdatedState(palette.isDark)
    val prevSurah = remember(surah.id, surahs) { surahs.find { it.id == surah.id - 1 } }
    val nextSurah = remember(surah.id, surahs) { surahs.find { it.id == surah.id + 1 } }
    val latestPrevSurah by rememberUpdatedState(prevSurah)
    val latestNextSurah by rememberUpdatedState(nextSurah)

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            fun dp(v: Float): Int = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, ctx.resources.displayMetrics
            ).toInt()

            val scrollView = ScrollView(ctx).apply {
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                isVerticalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            }

            val rootLayout = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }

            // 1. Inverted High-Contrast Surah Header Row
            val headerRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(10f)
                    bottomMargin = dp(8f)
                }
                setOnClickListener { vm.toggleChrome() }
            }

            val rightLine = View(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(0, dp(1f), 1f)
            }
            val surahPill = TextView(ctx).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(dp(20f), dp(6f), dp(20f), dp(6f))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginStart = dp(12f)
                    marginEnd = dp(12f)
                }
            }
            val leftLine = View(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(0, dp(1f), 1f)
            }
            headerRow.addView(rightLine)
            headerRow.addView(surahPill)
            headerRow.addView(leftLine)
            rootLayout.addView(headerRow)

            // 2. Centered Warm-Gold Bismillah (NO horizontal line below — clean balanced spacing only)
            val bismillahView = TextView(ctx).apply {
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                textDirection = View.TEXT_DIRECTION_RTL
                gravity = Gravity.CENTER
                includeFontPadding = false
                fontFeatureSettings = "\"kern\" 1, \"liga\" 1, \"calt\" 1"
                text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
                setPadding(dp(8f), dp(12f), dp(8f), dp(16f))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setOnClickListener { vm.toggleChrome() }
            }
            rootLayout.addView(bismillahView)

            // 3. ONE Continuous Full-Surah TextView (100% Justified, 1.08f line spacing, 0 mid-breaks)
            val quranTextView = TextView(ctx).apply {
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                textDirection = View.TEXT_DIRECTION_RTL
                textAlignment = View.TEXT_ALIGNMENT_VIEW_START
                includeFontPadding = false
                fontFeatureSettings = "\"kern\" 1, \"liga\" 1, \"calt\" 1"
                setPadding(0, textPadTopPx, 0, textPadBottomPx)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    breakStrategy = LineBreaker.BREAK_STRATEGY_HIGH_QUALITY
                    hyphenationFrequency = Layout.HYPHENATION_FREQUENCY_NONE
                    justificationMode = LineBreaker.JUSTIFICATION_MODE_INTER_WORD
                } else {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        @Suppress("DEPRECATION")
                        breakStrategy = Layout.BREAK_STRATEGY_HIGH_QUALITY
                        hyphenationFrequency = Layout.HYPHENATION_FREQUENCY_NONE
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        @Suppress("DEPRECATION")
                        justificationMode = Layout.JUSTIFICATION_MODE_INTER_WORD
                    }
                }
            }

            // Accurate Ayah Tap -> Instant Highlight + Offline Tafsir; Double Tap -> Toggle Bars
            val tapDetector = GestureDetector(
                ctx,
                object : GestureDetector.SimpleOnGestureListener() {
                    override fun onDown(e: MotionEvent): Boolean = true

                    override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                        val doc = bridge.preparedDoc ?: return false
                        val l = quranTextView.layout ?: return false
                        val x = (e.x - quranTextView.totalPaddingLeft + quranTextView.scrollX).coerceAtLeast(0f)
                        val y = (e.y - quranTextView.totalPaddingTop + quranTextView.scrollY).toInt().coerceAtLeast(0)
                        if (y < 0 || y > l.height) {
                            vm.toggleChrome()
                            return true
                        }
                        val line = l.getLineForVertical(y)
                        val offset = l.getOffsetForHorizontal(line, x)
                        val matched = doc.ranges.firstOrNull { offset in it.start..it.end }
                        if (matched != null) {
                            // Apply highlight synchronously on the tap frame for zero-latency visual feedback
                            applyAyahHighlightInPlace(bridge.holder, doc, matched.ayahNumber, latestIsDark)
                            val s = latestSurah
                            vm.onAyahTapped(s.id, s.name, matched.ayahNumber)
                        } else {
                            vm.toggleChrome()
                        }
                        return true
                    }

                    override fun onDoubleTap(e: MotionEvent): Boolean {
                        vm.toggleChrome()
                        return true
                    }
                }
            )

            quranTextView.setOnTouchListener { _, event ->
                tapDetector.onTouchEvent(event)
                true
            }
            rootLayout.addView(quranTextView)

            // 4. Clean Prev / Next Surah Footer inside ScrollView
            val navRow = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutDirection = View.LAYOUT_DIRECTION_RTL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(22f)
                    bottomMargin = dp(8f)
                }
            }
            val prevBtn = TextView(ctx).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(dp(14f), dp(12f), dp(14f), dp(12f))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(6f)
                }
                setOnClickListener { latestPrevSurah?.let { vm.selectSurah(it.id) } }
            }
            val nextBtn = TextView(ctx).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(dp(14f), dp(12f), dp(14f), dp(12f))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(6f)
                }
                setOnClickListener { latestNextSurah?.let { vm.selectSurah(it.id) } }
            }
            navRow.addView(prevBtn)
            navRow.addView(nextBtn)
            rootLayout.addView(navRow)

            scrollView.addView(rootLayout)

            // Pause auto-scroll instantly on touch; auto-resume 1s after lift (zero Compose recomposition)
            scrollView.setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                        bridge.isUserTouching = true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        bridge.isUserTouching = false
                        bridge.touchReleasedAtNanos = System.nanoTime()
                    }
                }
                false
            }

            // Track scroll progress without recomposing QuranTextCanvas
            var lastY = 0
            scrollView.viewTreeObserver.addOnScrollChangedListener {
                val y = scrollView.scrollY
                bridge.currentScrollY = y
                bridge.lastScrollChangedAtMs = System.currentTimeMillis()
                val child = scrollView.getChildAt(0)
                if (child != null) {
                    val max = (child.height - scrollView.height).coerceAtLeast(1)
                    bridge.readingProgress.floatValue = (y.toFloat() / max.toFloat()).coerceIn(0f, 1f)
                }
                if (!vm.isAutoScrolling.value) {
                    if (y > lastY + 36) vm.setChromeVisible(false)
                    else if (y < lastY - 36) vm.setChromeVisible(true)
                }
                lastY = y
            }

            val holder = SurahReaderHolder(
                scrollView = scrollView,
                rootLayout = rootLayout,
                surahPill = surahPill,
                leftLine = leftLine,
                rightLine = rightLine,
                bismillahView = bismillahView,
                quranTextView = quranTextView,
                navRow = navRow,
                prevBtn = prevBtn,
                nextBtn = nextBtn
            )
            bridge.holder = holder
            scrollView.tag = holder
            scrollView
        },
        update = { sv ->
            val h = sv.tag as SurahReaderHolder
            bridge.holder = h

            // Strictly guarded updates: NEVER touch layout/measure properties unless value actually changed
            if (h.appliedBgColor != bgColorArgb) {
                h.scrollView.setBackgroundColor(bgColorArgb)
                h.appliedBgColor = bgColorArgb
            }

            if (h.appliedSideMargin != sideMarginPx ||
                h.appliedTopInset != topInsetPx ||
                h.appliedBottomInset != bottomInsetPx
            ) {
                h.rootLayout.setPadding(sideMarginPx, topInsetPx, sideMarginPx, bottomInsetPx)
                h.appliedSideMargin = sideMarginPx
                h.appliedTopInset = topInsetPx
                h.appliedBottomInset = bottomInsetPx
            }

            val surahChanged = h.appliedSurahId != surah.id
            val themeChanged = h.appliedTextColor != textColorArgb

            if (surahChanged || themeChanged) {
                h.surahPill.text = "سورة ${surah.name}"
                h.surahPill.setTextColor(bgColorArgb)
                h.surahPill.background = GradientDrawable().apply {
                    setColor(textColorArgb)
                    cornerRadius = TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP, 20f, sv.resources.displayMetrics
                    )
                }
                h.leftLine.setBackgroundColor(lineColorArgb)
                h.rightLine.setBackgroundColor(lineColorArgb)
            }

            // Bismillah: warm soft gold (#E6CE82 dark / #8F701E light), skipped for Surah 1 & Surah 9
            val showBismillah = (surah.id != 1 && surah.id != 9)
            val targetBismillahVis = if (showBismillah) View.VISIBLE else View.GONE
            if (h.bismillahView.visibility != targetBismillahVis) {
                h.bismillahView.visibility = targetBismillahVis
            }
            if (showBismillah) {
                if (uthmanicTypeface != null && h.bismillahView.typeface !== uthmanicTypeface) {
                    h.bismillahView.typeface = uthmanicTypeface
                }
                if (h.appliedBismillahColor != bismillahColorArgb) {
                    h.bismillahView.setTextColor(bismillahColorArgb)
                    h.appliedBismillahColor = bismillahColorArgb
                }
                if (h.appliedFontSizeSp != fontSizeSp) {
                    h.bismillahView.setTextSize(TypedValue.COMPLEX_UNIT_SP, (fontSizeSp + 1.5f).coerceAtMost(35f))
                }
            }

            // Full-Surah Continuous TextView — strictly guarded against redundant StaticLayout re-measures
            val tv = h.quranTextView
            if (uthmanicTypeface != null && tv.typeface !== uthmanicTypeface) {
                tv.typeface = uthmanicTypeface
            }
            if (themeChanged) {
                tv.setTextColor(textColorArgb)
                h.appliedTextColor = textColorArgb
            }
            if (h.appliedFontSizeSp != fontSizeSp) {
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, fontSizeSp)
                h.appliedFontSizeSp = fontSizeSp
            }
            if (h.appliedLineSpacing != lineSpacingMultiplier) {
                tv.setLineSpacing(0f, lineSpacingMultiplier)
                h.appliedLineSpacing = lineSpacingMultiplier
            }

            val doc = preparedDoc
            if (doc != null && doc.surahId == surah.id && h.appliedDocRef !== doc) {
                tv.setText(doc.spannable, TextView.BufferType.SPANNABLE)
                h.appliedDocRef = doc
                h.highlightFgSpan = null
                h.highlightBgSpan = null
                h.highlightedAyahNumber = null
                // Re-apply highlight if an ayah was selected across theme toggle
                val activeHighlight = vm.highlightedAyahNumber.value
                if (activeHighlight != null) {
                    applyAyahHighlightInPlace(h, doc, activeHighlight, palette.isDark)
                }
            }

            // Prev / Next Surah buttons (only update when surah or theme actually changes)
            val prevId = prevSurah?.id ?: -1
            val nextId = nextSurah?.id ?: -1
            if (h.appliedPrevSurahId != prevId || h.appliedNextSurahId != nextId || themeChanged) {
                val btnBg = GradientDrawable().apply {
                    setColor(surfaceColorArgb)
                    setStroke(
                        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1f, sv.resources.displayMetrics).toInt(),
                        borderColorArgb
                    )
                    cornerRadius = TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP, 22f, sv.resources.displayMetrics
                    )
                }
                if (prevSurah != null) {
                    h.prevBtn.visibility = View.VISIBLE
                    h.prevBtn.text = "‹  سورة ${prevSurah.name}"
                    h.prevBtn.setTextColor(textColorArgb)
                    h.prevBtn.background = btnBg.constantState?.newDrawable()?.mutate() ?: btnBg
                } else {
                    h.prevBtn.visibility = View.GONE
                }
                if (nextSurah != null) {
                    h.nextBtn.visibility = View.VISIBLE
                    h.nextBtn.text = "سورة ${nextSurah.name}  ›"
                    h.nextBtn.setTextColor(textColorArgb)
                    h.nextBtn.background = btnBg.constantState?.newDrawable()?.mutate() ?: btnBg
                } else {
                    h.nextBtn.visibility = View.GONE
                }
                h.appliedPrevSurahId = prevId
                h.appliedNextSurahId = nextId
            }

            h.appliedSurahId = surah.id
        }
    )
}

/**
 * Isolated 60fps auto-scroll engine:
 * LaunchedEffect is keyed ONLY on isAutoScrolling so tapping + / - NEVER cancels
 * or restarts the frame loop. Current speed is read live via rememberUpdatedState.
 */
@Composable
private fun AutoScrollEngine(
    vm: QuranViewModel,
    bridge: ReaderRuntimeBridge
) {
    val isAutoScrolling by vm.isAutoScrolling.collectAsState()
    val autoScrollSpeed by vm.autoScrollSpeed.collectAsState()
    val latestSpeed by rememberUpdatedState(autoScrollSpeed)
    val density = LocalDensity.current

    LaunchedEffect(isAutoScrolling) {
        if (!isAutoScrolling) return@LaunchedEffect
        var prevNanos = withFrameNanos { it }
        var fractionalPx = 0f

        while (true) {
            val nowNanos = withFrameNanos { it }
            val dtSec = ((nowNanos - prevNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            prevNanos = nowNanos

            // Pause immediately while user is touching and for 1 second after finger lift
            if (bridge.isUserTouching) {
                fractionalPx = 0f
                continue
            }
            if (bridge.touchReleasedAtNanos > 0L && (nowNanos - bridge.touchReleasedAtNanos) < 1_000_000_000L) {
                fractionalPx = 0f
                continue
            }

            val sv = bridge.holder?.scrollView ?: continue
            val child = sv.getChildAt(0) ?: continue
            val maxScroll = (child.height - sv.height).coerceAtLeast(0)
            if (sv.scrollY >= maxScroll && maxScroll > 0) {
                vm.setAutoScrolling(false)
                break
            }

            val pxPerSec = with(density) { (BASE_SCROLL_DP_PER_SEC * latestSpeed).dp.toPx() }
            fractionalPx += pxPerSec * dtSec
            val step = fractionalPx.toInt()
            if (step > 0) {
                sv.scrollBy(0, step)
                fractionalPx -= step
            }
        }
    }
}

/**
 * Isolated highlight & O(1) ayah scroll controller:
 * Updates ONLY Spannable spans + invalidate() and O(1) layout.getLineTop(line).
 */
@Composable
private fun AyahHighlightAndScrollController(
    vm: QuranViewModel,
    isDark: Boolean,
    topInsetPx: Int,
    bridge: ReaderRuntimeBridge
) {
    val highlightedAyah by vm.highlightedAyahNumber.collectAsState()
    val tafsirState by vm.tafsirState.collectAsState()

    LaunchedEffect(highlightedAyah, isDark) {
        applyAyahHighlightInPlace(
            holder = bridge.holder,
            doc = bridge.preparedDoc,
            ayahNumber = highlightedAyah,
            isDark = isDark
        )
    }

    LaunchedEffect(tafsirState.scrollToAyahRequest) {
        val targetAyah = tafsirState.scrollToAyahRequest ?: return@LaunchedEffect
        val h = bridge.holder
        val doc = bridge.preparedDoc
        if (h != null && doc != null) {
            val range = doc.rangeByAyah[targetAyah]
            val layout = h.quranTextView.layout
            if (range != null && layout != null) {
                val line = layout.getLineForOffset(range.start.coerceIn(0, layout.text.length))
                val lineTop = layout.getLineTop(line)
                val targetScrollY = (h.quranTextView.top + h.quranTextView.totalPaddingTop + lineTop - topInsetPx - 48)
                    .coerceAtLeast(0)
                h.scrollView.smoothScrollTo(0, targetScrollY)
            }
        }
        vm.consumeScrollToAyahRequest()
    }
}

@Composable
private fun TopReaderBar(
    surah: SurahInfo,
    palette: MonochromePalette,
    vm: QuranViewModel,
    readingProgress: MutableFloatState,
    modifier: Modifier = Modifier
) {
    val isChromeVisible by vm.isChromeVisible.collectAsState()

    AnimatedVisibility(
        visible = isChromeVisible,
        enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { -it / 2 },
        exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { -it / 2 },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.background)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { vm.openSurahSheet(true) }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        contentDescription = "فهرس السور",
                        tint = palette.text,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Text(
                    text = "سورة ${surah.name}  ·  الجزء ${ArabicTextUtil.toArabicIndicDigits(surah.juz)}",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                IconButton(onClick = { vm.openSettingsSheet(true) }) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "الإعدادات",
                        tint = palette.text,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            ReadingProgressLine(
                readingProgress = readingProgress,
                palette = palette
            )
        }
    }
}

@Composable
private fun ReadingProgressLine(
    readingProgress: MutableFloatState,
    palette: MonochromePalette
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(palette.border)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(readingProgress.floatValue)
                .height(2.dp)
                .background(palette.text.copy(alpha = 0.55f))
        )
    }
}

@Composable
private fun AutoScrollPill(
    palette: MonochromePalette,
    vm: QuranViewModel,
    modifier: Modifier = Modifier
) {
    val isChromeVisible by vm.isChromeVisible.collectAsState()
    val isAutoScrolling by vm.isAutoScrolling.collectAsState()
    val autoScrollSpeed by vm.autoScrollSpeed.collectAsState()

    val pillVisible = isChromeVisible || isAutoScrolling
    val pillAlpha by animateFloatAsState(
        targetValue = if (isChromeVisible) 1f else 0.24f,
        animationSpec = tween(260),
        label = "pillAlpha"
    )

    AnimatedVisibility(
        visible = pillVisible,
        enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 2 },
        exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { it / 2 },
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .alpha(pillAlpha)
                .clip(RoundedCornerShape(28.dp))
                .background(palette.surface.copy(alpha = 0.90f))
                .border(1.dp, palette.border, RoundedCornerShape(28.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(palette.text)
                    .clickable { vm.toggleAutoScrolling() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isAutoScrolling) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isAutoScrolling) "إيقاف" else "تشغيل",
                    tint = palette.background,
                    modifier = Modifier.size(20.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable { vm.stepAutoScrollSpeed(-0.1f) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "أبطأ",
                    tint = palette.text,
                    modifier = Modifier.size(16.dp)
                )
            }

            Text(
                text = String.format(Locale.US, "%.1fx", autoScrollSpeed),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = palette.text,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable { vm.stepAutoScrollSpeed(0.1f) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "أسرع",
                    tint = palette.text,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsOverlay(
    vm: QuranViewModel,
    palette: MonochromePalette
) {
    val show by vm.showSettingsSheet.collectAsState()
    if (!show) return

    val isDark by vm.isDarkTheme.collectAsState()
    val fontSizeSp by vm.fontSizeSp.collectAsState()
    val speed by vm.autoScrollSpeed.collectAsState()

    SettingsBottomSheet(
        settings = AppSettings(
            isDarkTheme = isDark,
            fontSizeSp = fontSizeSp,
            autoScrollSpeed = speed
        ),
        palette = palette,
        onSetDarkTheme = { vm.setDarkTheme(it) },
        onSetFontSize = { vm.setFontSize(it) },
        onSetAutoScrollSpeed = { vm.setAutoScrollSpeed(it) },
        onDismiss = { vm.openSettingsSheet(false) }
    )
}

@Composable
private fun SurahIndexOverlay(
    vm: QuranViewModel,
    surahs: List<SurahInfo>,
    currentSurahId: Int,
    palette: MonochromePalette
) {
    val show by vm.showSurahSheet.collectAsState()
    if (!show) return

    SurahIndexBottomSheet(
        surahs = surahs,
        currentSurahId = currentSurahId,
        palette = palette,
        onSelectSurah = { vm.selectSurah(it) },
        onDismiss = { vm.openSurahSheet(false) }
    )
}

@Composable
private fun TafsirOverlay(
    vm: QuranViewModel,
    totalAyahs: Int,
    palette: MonochromePalette
) {
    val tafsirState by vm.tafsirState.collectAsState()
    val activeTafsir = tafsirState.selectedTafsir ?: return

    TafsirBottomSheet(
        tafsir = activeTafsir,
        totalAyahs = totalAyahs,
        activeTab = tafsirState.activeTab,
        palette = palette,
        onSelectTab = { vm.selectTafsirTab(it) },
        onPrevAyah = { vm.navigateTafsirAyah(-1) },
        onNextAyah = { vm.navigateTafsirAyah(1) },
        onCopy = { vm.copyTafsirAyah(activeTafsir) },
        onDismiss = { vm.closeTafsirSheet() }
    )
}
