package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Responsive layout container that renders [singlePane] on compact screens
 * and switches to a weighted two-column split ([primaryPane] + [secondaryPane])
 * once available width meets [splitThreshold].
 */
@Composable
fun AdaptiveSplitPane(
    modifier: Modifier = Modifier,
    splitThreshold: Dp = 760.dp,
    primaryWeight: Float = 0.56f,
    secondaryWeight: Float = 0.44f,
    singlePane: @Composable () -> Unit,
    primaryPane: @Composable () -> Unit,
    secondaryPane: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = modifier) {
        if (maxWidth >= splitThreshold) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(primaryWeight).fillMaxHeight()) {
                    primaryPane()
                }
                Box(modifier = Modifier.weight(secondaryWeight).fillMaxHeight()) {
                    secondaryPane()
                }
            }
        } else {
            singlePane()
        }
    }
}
