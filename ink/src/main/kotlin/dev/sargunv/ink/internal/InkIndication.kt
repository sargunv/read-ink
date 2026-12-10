package dev.sargunv.ink.internal

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.CompositionLocal
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.isSupported
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.currentValueOf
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
 *
 * Inversion uses the difference blend mode, which Android supports from API 29. On older versions
 * the pressed element is instead covered with a translucent layer of [fallbackColor] (the theme's
 * content color), which reads as gray on the panel.
 *
 * Inverting twice restores the original, so two indications that share one interaction source and
 * overlap (a pressable row and a control inside it) cancel out where they overlap. Give the inner
 * control no indication of its own.
 */
internal class InkIndication(private val fallbackColor: CompositionLocal<Color>) :
  IndicationNodeFactory {
  override fun create(interactionSource: InteractionSource): DelegatableNode =
    InkIndicationNode(interactionSource, fallbackColor)

  override fun equals(other: Any?): Boolean =
    other is InkIndication && other.fallbackColor == fallbackColor

  override fun hashCode(): Int = fallbackColor.hashCode()

  companion object {
    const val MinPressMillis: Long = 80
  }
}

private val invertSupported = BlendMode.Difference.isSupported()

private class InkIndicationNode(
  private val interactionSource: InteractionSource,
  private val fallbackColor: CompositionLocal<Color>,
) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {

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
    if (!pressed) return
    if (invertSupported) {
      drawRect(Color.White, blendMode = BlendMode.Difference)
    } else {
      drawRect(currentValueOf(fallbackColor), alpha = FallbackPressAlpha)
    }
  }
}

/** Opacity of the press overlay where inversion is not supported; lands on a mid panel gray. */
private const val FallbackPressAlpha = 0.3f
