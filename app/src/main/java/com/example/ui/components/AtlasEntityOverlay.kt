package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CatchingPokemon
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AtlasTrainerEntity
import com.example.domain.AtlasVisibleEntities
import com.example.domain.AtlasWildEntity
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IbmPlexMonoFontFamily
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalEmerald
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Viewport-culled overlay showing roaming wild Pokémon markers and patrolling route trainer
 * NPCs directly over the zoomed World Atlas map.
 */
@Composable
fun AtlasEntityOverlay(
    entities: AtlasVisibleEntities,
    onTapWild: (AtlasWildEntity) -> Unit,
    onTapTrainer: (AtlasTrainerEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    if (entities.wild.isEmpty() && entities.trainers.isEmpty()) return
    val inf = rememberInfiniteTransition(label = "atlas_entities_bob")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(tween(2600), RepeatMode.Restart),
        label = "bob_phase"
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()

        entities.wild.forEach { wild ->
            val bobPx = (sin(phase + wild.phaseOffset) * 4f).roundToInt()
            val px = (wild.x * wPx).roundToInt()
            val py = (wild.y * hPx).roundToInt() + bobPx
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset { IntOffset(px - 24, py - 24) }
                    .minimumInteractiveComponentSize()
                    .clickable { onTapWild(wild) }
                    .semantics {
                        contentDescription = "Wild ${wild.speciesName} level ${wild.level}" +
                            if (wild.isShiny) " shiny" else ""
                    }
                    .testTag("atlas_wild_${wild.entityId}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(DarkInk.copy(alpha = 0.85f))
                        .border(1.5.dp, if (wild.isShiny) TacticalAmber else TacticalEmerald, CircleShape)
                ) {
                    Icon(
                        imageVector = if (wild.isShiny) Icons.Rounded.AutoAwesome else Icons.Rounded.CatchingPokemon,
                        contentDescription = null,
                        tint = if (wild.isShiny) TacticalAmber else TacticalEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = "${wild.speciesName} ${wild.level}",
                    fontFamily = IbmPlexMonoFontFamily,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (wild.isShiny) TacticalAmber else IceWhite,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(DarkInk.copy(alpha = 0.78f))
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                )
            }
        }

        entities.trainers.forEach { tr ->
            val px = (tr.x * wPx).roundToInt()
            val py = (tr.y * hPx).roundToInt()
            val accent = when {
                tr.defeated -> TacticalEmerald
                tr.scaledLevel >= 40 -> SensorCrimson
                else -> ScannerCyan
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset { IntOffset(px - 24, py - 24) }
                    .minimumInteractiveComponentSize()
                    .clickable { onTapTrainer(tr) }
                    .semantics {
                        contentDescription = "${tr.trainerClass} ${tr.name} level ${tr.scaledLevel}" +
                            if (tr.defeated) " defeated" else ""
                    }
                    .testTag("atlas_trainer_${tr.trainerId}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(DarkInk.copy(alpha = 0.9f))
                        .border(1.5.dp, accent, RoundedCornerShape(6.dp))
                ) {
                    Icon(
                        imageVector = if (tr.defeated) Icons.Rounded.CheckCircle else Icons.Rounded.Person,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = "${tr.name} Lv.${tr.scaledLevel}",
                    fontFamily = IbmPlexMonoFontFamily,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(3.dp))
                        .background(DarkInk.copy(alpha = 0.82f))
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                )
            }
        }
    }
}
