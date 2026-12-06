package com.dero.juststudykorean.ui.games.stage

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.dero.juststudykorean.ui.theme.JustStudyTheme
import com.dero.juststudykorean.ui.theme.LightJustStudyColors
import com.dero.juststudykorean.ui.theme.Tokens

/**
 * The colours of the Games scene. [NIGHT] (dark theme) keeps every colour it had; [DUSK] is the light theme's sunset
 * (design/games-atardecer.md). Beom, Deung, the lanterns, the water and the petals are the same in both.
 */
class ScenePalette(
    val dusk: Boolean,
    val skyTop: Color, val skyMid: Color, val skyLow: Color, val glow: Color,
    val haloInner: Color, val discCore: Color, val discEdge: Color, val face: Color, val laughFace: Color,
    val far: Color, val midTop: Color, val midBottom: Color, val mist: Float, val mist2: Float,
    val near: Color, val nearEdge: Color, val grass: Color, val window: Color,
    val fireOut: Color, val fireMid: Color, val fireCore: Color, val fireHalo: Color, val fireHaloAlpha: Float, val flicker: Float, val ember: Color, val smoke: Color, val smokeAlpha: Float,
    val sticks: Color, val stones: Color, val tips: Color,
    /** Text and icons drawn over the scene (game name, won pill, pause, the opening title). */
    val ink: Color, val inkKo: Color,
)

val NIGHT = ScenePalette(
    dusk = false,
    skyTop = Tokens.NightDeep, skyMid = Tokens.Night, skyLow = Tokens.Action, glow = Tokens.SkyMid.copy(alpha = 0.28f),
    haloInner = Tokens.SkyLight.copy(alpha = 0.30f), discCore = Color.White, discEdge = Tokens.SkyLight,
    face = Tokens.NightShade.copy(alpha = 0.5f), laughFace = Tokens.NightShade.copy(alpha = 0.6f),
    far = Tokens.SkyMid.copy(alpha = 0.35f), midTop = Tokens.NightShade, midBottom = Tokens.Night, mist = 0.09f, mist2 = 0.06f,
    near = Tokens.NightDeep, nearEdge = Tokens.NightShade, grass = Tokens.NightShade, window = Tokens.Lantern,
    fireOut = Tokens.LanternRed, fireMid = Tokens.Lantern, fireCore = Color.White, fireHalo = Tokens.Lantern, fireHaloAlpha = 0.25f, flicker = 0.1f, ember = Tokens.Lantern,
    smoke = Tokens.SkyLight, smokeAlpha = 1f, sticks = Tokens.NightShade, stones = Tokens.NightShade, tips = Tokens.NightDeep,
    ink = Color.White, inkKo = Tokens.SkyLight,
)

val DUSK = ScenePalette(
    dusk = true,
    skyTop = Tokens.DuskTop, skyMid = Tokens.DuskMid, skyLow = Tokens.DuskLow, glow = Tokens.DuskGlow.copy(alpha = 0.35f),
    haloInner = Tokens.SunEdge.copy(alpha = 0.30f), discCore = Tokens.SunCore, discEdge = Tokens.SunEdge,
    face = Tokens.DuskMidHillLow.copy(alpha = 0.55f), laughFace = Tokens.DuskMidHillLow.copy(alpha = 0.55f),
    far = Tokens.DuskFar.copy(alpha = 0.55f), midTop = Tokens.DuskMidHill, midBottom = Tokens.DuskMidHillLow, mist = 0.14f, mist2 = 0.10f,
    near = Tokens.DuskNear, nearEdge = Tokens.DuskGrass, grass = Tokens.DuskGrass, window = Tokens.DuskWindow,
    fireOut = Tokens.FireBlueOut, fireMid = Tokens.FireBlueMid, fireCore = Tokens.FireBlueCore, fireHalo = Tokens.FireBlueMid, fireHaloAlpha = 0.4f, flicker = 0.16f, ember = Tokens.FireBlueEmber,
    smoke = Tokens.DuskSmoke, smokeAlpha = 0.45f / 0.5f, sticks = Tokens.DuskNear, stones = Tokens.DuskGrass, tips = Tokens.DuskGrass,
    // 0.18.1, the owner: the blue fire brighter and livelier (vivid blues, a stronger halo and flicker).
    // White on dusk-top / dusk-mid is 2.4:1 and 1.9:1 (needs 4.5:1): the ficha's fallback, 5.9:1 and 7.3:1.
    ink = Tokens.DuskInk, inkKo = Tokens.DuskInk,
)

/** The scene follows the app's theme at once (a change with Games open repaints it, the round goes on). */
@Composable
@ReadOnlyComposable
fun scenePalette(): ScenePalette = if (JustStudyTheme.colors === LightJustStudyColors) DUSK else NIGHT
