package com.example.umix.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.umix.data.Notifications
import com.example.umix.ui.theme.*

/**
 * Menu lateral de notificações: entra deslizando pela direita (lado do sino).
 * Carrega notificações reais (curtidas, comentários, seguidores, pagamentos) ou exibe o estado vazio.
 */
@Composable
fun NotificationsDrawer(
    visible: Boolean,
    userUid: String = "",
    onDismiss: () -> Unit
) {
    BackHandler(enabled = visible, onBack = onDismiss)
    val notifications by Notifications.repository.notifications.collectAsState()

    LaunchedEffect(visible, userUid) {
        if (visible && userUid.isNotBlank()) {
            Notifications.repository.loadFor(userUid)
        }
    }

    AnimatedVisibility(visible = visible, enter = fadeIn(tween(250)), exit = fadeOut(tween(220))) {
        Box(
            Modifier
                .fillMaxSize()
                .background(UmixNavDark.copy(alpha = 0.35f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(tween(340, easing = FastOutSlowInEasing)) { it },
            exit = slideOutHorizontally(tween(280, easing = FastOutSlowInEasing)) { it }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(0.82f)
                    .background(UmixCream, RoundedCornerShape(topStart = 32.dp, bottomStart = 32.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .safeDrawingPadding()
                    .padding(horizontal = 22.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Notificações",
                        style = TextStyle(fontFamily = Fraunces, fontWeight = FontWeight.Bold, fontSize = 22.sp),
                        color = UmixTextDark,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.offset(x = 12.dp)) {
                        Icon(Icons.Outlined.Close, contentDescription = "Fechar", tint = UmixInk)
                    }
                }

                if (notifications.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .background(UmixCardYellow, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.NotificationsNone,
                                contentDescription = null,
                                tint = UmixNavy,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Não há notificações novas",
                            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
                            color = UmixTextDark,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Curtidas, comentários e novos seguidores vão aparecer aqui.",
                            style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
                            color = UmixTextSoft,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    Spacer(Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        notifications.forEach { n ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (n.read) UmixCardYellow.copy(alpha = 0.6f) else UmixCardYellow)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = n.title,
                                    style = TextStyle(fontFamily = Montserrat, fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                    color = UmixTextDark
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = n.body,
                                    style = TextStyle(fontFamily = Montserrat, fontSize = 11.sp, lineHeight = 15.sp),
                                    color = UmixTextSoft
                                )
                                if (n.createdAt > 0L) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = relativeTime(n.createdAt),
                                        style = TextStyle(fontFamily = Mono, fontSize = 9.sp),
                                        color = UmixAccentBlue
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
