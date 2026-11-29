package com.example.umix.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import com.example.umix.data.ProfileCommunity
import com.example.umix.ui.theme.UmixCommunityBlue
import com.example.umix.ui.theme.UmixNavy
import com.example.umix.ui.theme.UmixYellowBright

/** Círculo da comunidade: foto escolhida na criação ou cor (amarela/azul) com ícone de grupo. */
@Composable
fun CommunityAvatar(community: ProfileCommunity, size: Dp, iconSize: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (community.highlight) UmixYellowBright else UmixCommunityBlue),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Outlined.Group, contentDescription = null, tint = UmixNavy, modifier = Modifier.size(iconSize))
        if (community.imageUri != null) {
            AsyncImage(
                model = community.imageUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
