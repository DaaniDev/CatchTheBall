package com.daanidev.catchtheball.utils

import androidx.compose.ui.graphics.Color
import com.daanidev.catchtheball.ui.theme.Blue
import com.daanidev.catchtheball.ui.theme.Orange
import com.daanidev.catchtheball.ui.theme.Pink
import com.daanidev.catchtheball.ui.theme.Purple
import com.daanidev.catchtheball.ui.theme.Red
import com.daanidev.catchtheball.ui.theme.Yellow

object CommonUtils {

    // Color per health state
    fun brickColor(health: Int, maxHealth: Int): Color {
        return when {
            maxHealth == 3 && health == 3 -> Red  // red — tough
            maxHealth == 3 && health == 2 -> Orange  // orange — damaged
            maxHealth == 3 && health == 1 -> Yellow  // yellow — critical
            maxHealth == 2 && health == 2 -> Purple  // purple — medium
            maxHealth == 2 && health == 1 -> Pink  // pink — damaged
            else -> Blue                         // blue — weak (1hp)
        }
    }

    fun brickGlowColor(health: Int, maxHealth: Int): Color =
        brickColor(health, maxHealth).copy(alpha = 0.35f)
}