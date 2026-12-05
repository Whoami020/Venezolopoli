package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Hiking
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Train
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.PlayerToken

fun PlayerToken.toIcon(): ImageVector = when (this) {
    PlayerToken.HAT -> Icons.Filled.School
    PlayerToken.CAR -> Icons.Filled.DirectionsCar
    PlayerToken.DOG -> Icons.Filled.Pets
    PlayerToken.SHIP -> Icons.Filled.DirectionsBoat
    PlayerToken.BOOT -> Icons.Filled.Hiking
    PlayerToken.CROWN -> Icons.Filled.EmojiEvents
    PlayerToken.DIAMOND -> Icons.Filled.Diamond
    PlayerToken.ROCKET -> Icons.Filled.RocketLaunch
    PlayerToken.STAR -> Icons.Filled.Star
    PlayerToken.ANCHOR -> Icons.Filled.Anchor
    PlayerToken.TRAIN -> Icons.Filled.Train
    PlayerToken.BOLT -> Icons.Filled.Bolt
}

