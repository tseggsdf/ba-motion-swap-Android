package com.qwe123535.bamotionswap.render

import com.qwe123535.bamotionswap.engine.AnimationPlayer
import com.qwe123535.bamotionswap.engine.LoadedModel

/** Everything the GL thread needs to draw one frame. Written by the UI thread, read by the GL thread. */
class ViewerState {
    @Volatile var model: LoadedModel? = null
    @Volatile var motionModel: LoadedModel? = null
    @Volatile var motionSwap = false

    val player = AnimationPlayer()
    val motionPlayer = AnimationPlayer()

    val camera = Camera()

    @Volatile var backgroundColor = floatArrayOf(0.06f, 0.08f, 0.12f)
    @Volatile var toonShading = true
    @Volatile var outlines = true
    @Volatile var groundShadow = true
    @Volatile var lightAngle = 0.9f
    @Volatile var lightHeight = 0.75f
    @Volatile var rimStrength = 0.35f
    @Volatile var shadowThreshold = 0.15f
    @Volatile var shadowSharpness = 0.06f
    @Volatile var outlineScale = 1f

    /** 0 = from the model, 1 = from the motion model, 2 = hidden */
    @Volatile var haloMode = 0
    /** 0 = from the model, 1 = from the motion model, 2 = hidden */
    @Volatile var headgearMode = 0
    /** 0 = all, 1 = no accessories, 2 = none */
    @Volatile var propsMode = 0

    /** A mouth shape code forced by the UI, or null to follow the animation. */
    @Volatile var forcedMouth: String? = null

    @Volatile var mouthEnabled = true

    /** 3D 环境（把游戏家具当场景摆在角色身后）；为 null 或关闭时不画。 */
    @Volatile var environmentModel: LoadedModel? = null
    @Volatile var environmentEnabled = false
    /** 环境摆放微调：绕 Y 轴旋转（度）、整体缩放、上下升降。 */
    @Volatile var environmentYaw = 0f
    @Volatile var environmentScale = 1f
    @Volatile var environmentLift = 0f

    /** 普通图片背景（cover 铺满）。和全景图同时存在时全景图盖在上面。 */
    @Volatile var backdropBitmap: android.graphics.Bitmap? = null
    @Volatile var backdropEnabled = false

    /** Set by the UI; the renderer uploads it as the equirectangular background and clears it. */
    @Volatile var panoramaBitmap: android.graphics.Bitmap? = null
    @Volatile var panoramaEnabled = true

    /** Bone name -> extra local rotation applied after the animation (manual posing). */
    @Volatile var boneOverrides: Map<String, FloatArray> = emptyMap()
    @Volatile var panoramaVersion = 0

    /** Set by the UI after changing the model; the renderer resets the camera once. */
    @Volatile var frameRequested = false
}
