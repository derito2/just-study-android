package com.dero.juststudykorean.ui.testing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dero.juststudykorean.ui.components.JsBottomBar
import com.dero.juststudykorean.ui.theme.JustStudyTheme

/** A screen over the plain bar with the phone's room: 40 dp of status bar and 48 dp of system buttons, which Robolectric doesn't have. */
@Composable
fun WithBar(content: @Composable () -> Unit) = Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    Spacer(Modifier.height(40.dp))
    Box(Modifier.weight(1f)) { content() }
    JsBottomBar(current = null, onSelect = {})
    Spacer(Modifier.fillMaxWidth().height(48.dp).background(JustStudyTheme.colors.action))
}
