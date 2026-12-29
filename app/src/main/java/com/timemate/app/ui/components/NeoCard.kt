package com.timemate.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.timemate.app.ui.theme.CardBackground
import com.timemate.app.ui.theme.ShadowDark
import com.timemate.app.ui.theme.ShadowLight

@Composable
fun NeoCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .shadow(
                elevation = 6.dp,
                shape = shape,
                ambientColor = ShadowDark.copy(alpha = 0.4f),
                spotColor = ShadowDark.copy(alpha = 0.4f)
            )
            .shadow(
                elevation = 6.dp,
                shape = shape,
                ambientColor = ShadowLight.copy(alpha = 0.9f),
                spotColor = ShadowLight.copy(alpha = 0.9f)
            )
            .clip(shape)
            .background(CardBackground)
            .then(
                if (onClick != null) Modifier.clickable { onClick() }
                else Modifier
            )
            .padding(16.dp),
        content = content
    )
}
