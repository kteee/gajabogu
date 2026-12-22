package com.kteee.triply.feature.trip.presentation.detail

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.splineBasedDecay
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Size
import com.kteee.triply.feature.trip.domain.model.Attachment
import java.net.URLEncoder
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Composable
fun AttachmentViewer(
    attachment: Attachment,
    onDismiss: () -> Unit,
) {
    when {
        attachment.mimeType.startsWith("image/") ->
            ImageViewerDialog(attachment = attachment, onDismiss = onDismiss)
        attachment.mimeType == "application/pdf" ->
            PdfViewerDialog(attachment = attachment, onDismiss = onDismiss)
    }
}

@Composable
private fun ImageViewerDialog(
    attachment: Attachment,
    onDismiss: () -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var renderedW by remember { mutableFloatStateOf(0f) }
    var renderedH by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    // Animatable 대신 Job으로 fling 직접 관리 — updateBounds 간섭 없음
    val flingHolder = remember { object { var job: Job? = null } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .navigationBarsPadding(),
        ) {
            val maxW = constraints.maxWidth.toFloat()
            val maxH = constraints.maxHeight.toFloat()

            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(attachment.url)
                    .size(Size.ORIGINAL)
                    .build(),
                contentDescription = attachment.name,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offsetX
                        translationY = offsetY
                    }
                    // 1st: zoom + pan (detectTransformGestures — 검증된 방식)
                    .pointerInput(renderedW, renderedH) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            flingHolder.job?.cancel()
                            val newScale = (scale * zoom).coerceIn(1f, 6f)
                            scale = newScale
                            val bx = maxOf(0f, (renderedW * newScale - maxW) / 2f)
                            val by = maxOf(0f, (renderedH * newScale - maxH) / 2f)
                            // scale 배율만큼 pan 증폭 → 콘텐츠 공간 1:1 이동 (느린 스크롤도 충분히 이동)
                            offsetX = (offsetX + pan.x * kotlin.math.sqrt(newScale)).coerceIn(-bx, bx)
                            offsetY = (offsetY + pan.y * kotlin.math.sqrt(newScale)).coerceIn(-by, by)
                        }
                    }
                    // 2nd: velocity 추적 + fling (Final pass — 소비된 이벤트도 수신)
                    .pointerInput(renderedW, renderedH) {
                        val decay = splineBasedDecay<Float>(this)
                        val vt = VelocityTracker()
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Final)
                                if (event.changes.any { it.pressed && !it.previousPressed }) {
                                    flingHolder.job?.cancel()
                                    vt.resetTracking()
                                }
                                when {
                                    event.changes.size == 1 && event.changes[0].pressed ->
                                        vt.addPosition(event.changes[0].uptimeMillis, event.changes[0].position)
                                    event.changes.size > 1 -> vt.resetTracking()
                                }
                                if (event.changes.all { !it.pressed }) {
                                    val velocity = vt.calculateVelocity()
                                    val currentScale = scale
                                    val bx = maxOf(0f, (renderedW * currentScale - maxW) / 2f)
                                    val by = maxOf(0f, (renderedH * currentScale - maxH) / 2f)
                                    flingHolder.job = scope.launch {
                                        coroutineScope {
                                            launch {
                                                // pan과 동일하게 scale 배율 적용
                                                AnimationState(initialValue = offsetX, initialVelocity = velocity.x * kotlin.math.sqrt(currentScale))
                                                    .animateDecay(decay) {
                                                        offsetX = value.coerceIn(-bx, bx)
                                                        if (value < -bx || value > bx) cancelAnimation()
                                                    }
                                            }
                                            launch {
                                                AnimationState(initialValue = offsetY, initialVelocity = velocity.y * kotlin.math.sqrt(currentScale))
                                                    .animateDecay(decay) {
                                                        offsetY = value.coerceIn(-by, by)
                                                        if (value < -by || value > by) cancelAnimation()
                                                    }
                                            }
                                        }
                                    }
                                    vt.resetTracking()
                                }
                            }
                        }
                    },
                contentScale = ContentScale.Fit,
                onSuccess = { state ->
                    val d = state.result.drawable
                    val iw = d.intrinsicWidth.toFloat()
                    val ih = d.intrinsicHeight.toFloat()
                    if (iw > 0 && ih > 0) {
                        val fitScale = minOf(maxW / iw, maxH / ih)
                        renderedW = iw * fitScale
                        renderedH = ih * fitScale
                    }
                },
            )

            // 상단 dim + 파일명
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(start = 16.dp, end = 52.dp, top = 16.dp, bottom = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = attachment.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // 닫기 버튼
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f)),
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "닫기",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }

            // 줌 상태일 때 원래 크기로 버튼
            if (scale > 1f) {
                TextButton(
                    onClick = {
                        flingHolder.job?.cancel()
                        scale = 1f
                        offsetX = 0f
                        offsetY = 0f
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp),
                ) {
                    Text("원래 크기로", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun PdfViewerDialog(
    attachment: Attachment,
    onDismiss: () -> Unit,
) {
    val viewerUrl = remember(attachment.url) {
        val encoded = URLEncoder.encode(attachment.url, "UTF-8")
        "https://docs.google.com/gview?embedded=true&url=$encoded"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White),
        ) {
            var loading by remember { mutableStateOf(true) }

            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                loading = false
                            }
                        }
                        settings.apply {
                            javaScriptEnabled = true
                            loadWithOverviewMode = true
                            useWideViewPort = true
                            setSupportZoom(true)
                            builtInZoomControls = true
                            displayZoomControls = false
                        }
                        loadUrl(viewerUrl)
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 56.dp), // 헤더 영역 확보
            )

            // 상단 헤더
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(Color.White)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "닫기",
                        tint = Color(0xFF555555),
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = attachment.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1A1A1A),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                )
            }

            HorizontalDivider(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(top = 56.dp),
                thickness = 1.dp,
                color = Color(0xFFF0F0F0),
            )

            if (loading) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(
                        color = Color(0xFF3CC8A1),
                        modifier = Modifier.size(36.dp),
                    )
                    Text("PDF 불러오는 중...", fontSize = 13.sp, color = Color(0xFF888888))
                }
            }
        }
    }
}
