package com.dero.juststudykorean.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Material's IconButton (same size and place) with the app's press (D0229-1): Material's only knows the grey ripple. The clip is Material's too: without it the icons draw a hair different. */
@Composable
fun IconButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) =
    Box(modifier.minimumInteractiveComponentSize().size(40.dp).clickable(enabled = enabled, role = Role.Button, onClick = onClick).clip(CircleShape), Alignment.Center) { content() }
