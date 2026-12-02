package pl.raillog.app.core.designsystem.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import pl.raillog.app.core.designsystem.RailLogMotion
import java.math.BigDecimal
import java.math.BigInteger
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CockpitNumber(
    value: String,
    unit: String? = null,
    label: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
    animated: Boolean = true
) {
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            if (animated) {
                BaselineAnimatedCounter(
                    value = value,
                    textStyle = MaterialTheme.typography.displayLarge,
                    color = accentColor,
                    modifier = Modifier.alignByBaseline()
                )
            } else {
                Text(
                    text = value,
                    style = MaterialTheme.typography.displayLarge,
                    color = accentColor,
                    modifier = Modifier.alignByBaseline()
                )
            }
            if (unit != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alignByBaseline()
                )
            }
        }
        if (label != null) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BaselineAnimatedCounter(
    value: String,
    modifier: Modifier,
    textStyle: TextStyle,
    color: Color
) {
    Layout(
        modifier = modifier,
        content = {
            Text(
                text = value,
                style = textStyle,
                color = Color.Transparent,
                modifier = Modifier.clearAndSetSemantics { }
            )
            AnimatedCounter(value = value, textStyle = textStyle, color = color)
        }
    ) { measurables, constraints ->
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val baselineReference = measurables[0].measure(childConstraints)
        val animatedCounter = measurables[1].measure(childConstraints)
        val width = maxOf(baselineReference.width, animatedCounter.width)
        val height = maxOf(baselineReference.height, animatedCounter.height)
        val firstBaseline = baselineReference[FirstBaseline]
        layout(width, height, alignmentLines = mapOf(FirstBaseline to firstBaseline)) {
            animatedCounter.placeRelative(0, 0)
        }
    }
}

@Composable
fun AnimatedCounter(
    value: Int,
    suffix: String = "",
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.displayLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
    contentDescription: String = "${NumberFormat.getIntegerInstance(Locale.forLanguageTag("pl-PL")).format(value)}$suffix"
) {
    val formatted = NumberFormat.getIntegerInstance(Locale.forLanguageTag("pl-PL")).format(value)
    AnimatedCounterText(formatted, suffix, modifier, textStyle, color, contentDescription)
}

@Composable
fun AnimatedCounter(
    value: String,
    suffix: String = "",
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.displayLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
    contentDescription: String = "$value$suffix"
) {
    AnimatedCounterText(value, suffix, modifier, textStyle, color, contentDescription)
}

@Composable
private fun AnimatedCounterText(
    value: String,
    suffix: String,
    modifier: Modifier,
    textStyle: TextStyle,
    color: Color,
    accessibilityValue: String
) {
    val firstShowProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        firstShowProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 600, easing = RailLogMotion.emphasized)
        )
    }
    val finalDigits = remember(value) { value.filter { it.isDigit() } }
    val finalNumber = remember(finalDigits) { finalDigits.toBigIntegerOrNull() ?: BigInteger.ZERO }
    val visibleText: List<Char> = remember(value, firstShowProgress.value) {
        if (firstShowProgress.value >= 1f) {
            value.toList()
        } else {
            val currentDigits = BigDecimal(finalNumber)
                .multiply(BigDecimal(firstShowProgress.value.toDouble()))
                .toBigInteger()
                .toString()
                .padStart(finalDigits.length, '0')
            var digitIndex = 0
            value.map { character ->
                if (character.isDigit()) currentDigits.getOrElse(digitIndex++) { '0' } else character
            }
        }
    }
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = accessibilityValue },
        verticalAlignment = Alignment.Bottom
    ) {
            visibleText.forEachIndexed { index, character ->
                key(index) {
                    AnimatedContent(
                        targetState = character,
                        transitionSpec = {
                            val spec = spring<IntOffset>(
                                dampingRatio = RailLogMotion.snappy.dampingRatio,
                                stiffness = RailLogMotion.snappy.stiffness
                            )
                            slideInVertically(animationSpec = spec) { it } togetherWith
                                slideOutVertically(animationSpec = spec) { -it }
                        },
                        modifier = Modifier.clipToBounds(),
                        label = "counter-character-$index"
                    ) { animatedCharacter ->
                        Text(text = animatedCharacter.toString(), style = textStyle, color = color)
                    }
                }
            }
            if (suffix.isNotEmpty()) {
                Text(
                    text = suffix,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
    }
}
