package com.posecamera.s24.model

import androidx.annotation.DrawableRes
import com.posecamera.s24.R

enum class PosePack(val label: String) {
    EDITORIAL("Editorial"),
    STREET("Street"),
    COUPLES("Couples"),
    MY_POSES("My Poses")
}

data class PoseTemplate(
    val id: String,
    val name: String,
    val tip: String,
    val pack: PosePack,
    @DrawableRes val drawableRes: Int? = null,
    val filePath: String? = null
)

object PoseCatalog {
    val allPoses: List<PoseTemplate> = listOf(
        // Editorial Solo
        PoseTemplate(
            id = "editorial_jawline",
            name = "Jawline Hand",
            tip = "Fingertips lightly grazing cheekbone",
            pack = PosePack.EDITORIAL,
            drawableRes = R.drawable.pose_editorial_jawline
        ),
        PoseTemplate(
            id = "editorial_profile",
            name = "Side Profile",
            tip = "Chin lifted, hand near collarbone",
            pack = PosePack.EDITORIAL,
            drawableRes = R.drawable.pose_editorial_profile
        ),
        PoseTemplate(
            id = "editorial_hair",
            name = "Hair Tuck",
            tip = "Soft candid hand tucking hair",
            pack = PosePack.EDITORIAL,
            drawableRes = R.drawable.pose_editorial_hair
        ),
        PoseTemplate(
            id = "editorial_over_shoulder",
            name = "Over Shoulder",
            tip = "Turn 3/4 away, glance back",
            pack = PosePack.EDITORIAL,
            drawableRes = R.drawable.pose_editorial_over_shoulder
        ),
        PoseTemplate(
            id = "circle",
            name = "Circle Guide",
            tip = "Center subject or face",
            pack = PosePack.EDITORIAL,
            drawableRes = null
        ),

        // Street & Aesthetic
        PoseTemplate(
            id = "street_cafe",
            name = "Cafe Table",
            tip = "Elbows resting, cup near chest",
            pack = PosePack.STREET,
            drawableRes = R.drawable.pose_street_cafe
        ),
        PoseTemplate(
            id = "street_walk",
            name = "Candid Walk",
            tip = "Mid-stride street fashion walk",
            pack = PosePack.STREET,
            drawableRes = R.drawable.pose_street_walk
        ),
        PoseTemplate(
            id = "street_lean",
            name = "Wall Lean",
            tip = "Relaxed wall lean, one knee bent",
            pack = PosePack.STREET,
            drawableRes = R.drawable.pose_street_lean
        ),
        PoseTemplate(
            id = "street_seated",
            name = "Steps Seated",
            tip = "Seated on steps, arm on knee",
            pack = PosePack.STREET,
            drawableRes = R.drawable.pose_street_seated
        ),
        PoseTemplate(
            id = "street_power",
            name = "Power Stance",
            tip = "Arms crossed, confident wide stance",
            pack = PosePack.STREET,
            drawableRes = R.drawable.pose_street_power
        ),

        // Cinematic Couples
        PoseTemplate(
            id = "couple_slowdance",
            name = "Slow Dance",
            tip = "Intimate embrace, foreheads close",
            pack = PosePack.COUPLES,
            drawableRes = R.drawable.pose_couple_slowdance
        ),
        PoseTemplate(
            id = "couple_backhug",
            name = "Back Hug",
            tip = "Embrace from behind around waist",
            pack = PosePack.COUPLES,
            drawableRes = R.drawable.pose_couple_backhug
        ),
        PoseTemplate(
            id = "couple_walk",
            name = "Hand Walk",
            tip = "Walking side-by-side holding hands",
            pack = PosePack.COUPLES,
            drawableRes = R.drawable.pose_couple_walk
        ),
        PoseTemplate(
            id = "couple_forehead",
            name = "Forehead",
            tip = "Intimate close-up profiles",
            pack = PosePack.COUPLES,
            drawableRes = R.drawable.pose_couple_forehead
        )
    )

    fun byId(id: String, customPoses: List<PoseTemplate> = emptyList()): PoseTemplate? =
        customPoses.find { it.id == id } ?: allPoses.find { it.id == id }

    fun posesForPack(pack: PosePack, customPoses: List<PoseTemplate> = emptyList()): List<PoseTemplate> =
        if (pack == PosePack.MY_POSES) customPoses else allPoses.filter { it.pack == pack }
}
