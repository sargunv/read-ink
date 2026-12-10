package dev.sargunv.ink.internal

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Press feedback for e-ink: the pressed element is drawn inverted, instantly, with no ripple.
 *
 * Inversion is a pure black and white change, which the panel can show with its fastest waveform,
 * and it reads clearly on both light and dark content. A press stays visible for at least
 * [MinPressMillis] so that quick taps still show feedback on a slow panel.
 */
internal object InkIndication : IndicationNodeFactory {
  const val MinPressMillis: Long = 80

  override fun create(interactionSource: InteractionSource): DelegatableNode =
    InkIndicationNode(interactionSource)

  override fun equals(other: Any?): Boolean = other === this

  override fun hashCode(): Int = System.identityHashCode(this)
}

private class InkIndicationNode(private val interactionSource: InteractionSource) :
  Modifier.Node(), DrawModifierNode {

  private var pressed = false
  private var pressedAtNanos = 0L

  override fun onAttach() {
    coroutineScope.launch {
      val presses = mutableSetOf<PressInteraction.Press>()
      var releaseJob: Job? = null
      interactionSource.interactions.collect { interaction ->
        when (interaction) {
          is PressInteraction.Press -> presses += interaction
          is PressInteraction.Release -> presses -= interaction.press
          is PressInteraction.Cancel -> presses -= interaction.press
          else -> return@collect
        }
        releaseJob?.cancel()
        if (presses.isNotEmpty()) {
          setPressed(true)
        } else if (pressed) {
          releaseJob = launch {
            val heldMillis = (System.nanoTime() - pressedAtNanos) / 1_000_000
            delay(InkIndication.MinPressMillis - heldMillis)
            setPressed(false)
          }
        }
      }
    }
  }

  private fun setPressed(value: Boolean) {
    if (pressed == value) return
    pressed = value
    if (value) pressedAtNanos = System.nanoTime()
    invalidateDraw()
  }

  override fun ContentDrawScope.draw() {
    drawContent()
    if (pressed) drawRect(Color.White, blendMode = BlendMode.Difference)
  }
}
