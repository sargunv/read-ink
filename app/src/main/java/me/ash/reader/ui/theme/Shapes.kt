package me.ash.reader.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Stable
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.InkShapes

/** Ink's near-square corners, which suit e-ink better than Material's large radii. */
val Shapes = InkShapes()

// The Material-sized shapes below are unused in Read Ink; they stay so upstream changes merge.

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
