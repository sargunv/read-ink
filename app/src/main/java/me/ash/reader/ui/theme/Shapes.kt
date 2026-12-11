package me.ash.reader.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Stable
import androidx.compose.ui.unit.dp

// Paper draws square corners; upstream's own rounded shapes are unused in Read Ink and stay so
// upstream changes merge.

@Stable
val Shape20 = RoundedCornerShape(20.0.dp)

@Stable
val Shape24 = RoundedCornerShape(24.0.dp)

@Stable
val Shape32 = RoundedCornerShape(32.0.dp)

@Stable
val ShapeTop32 = RoundedCornerShape(32.0.dp, 32.0.dp, 0.0.dp, 0.0.dp)

@Stable
val ShapeBottom32 = RoundedCornerShape(0.0.dp, 0.0.dp, 32.0.dp, 32.0.dp)
