package com.example.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LaptopMac
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbShade
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.HabitIconType
import com.example.data.model.TimeOfDaySlot

fun HabitIconType.toVector(): ImageVector = when (this) {
  HabitIconType.CHECK -> Icons.Filled.CheckCircle
  HabitIconType.BOOK -> Icons.Filled.MenuBook
  HabitIconType.FITNESS -> Icons.Filled.FitnessCenter
  HabitIconType.WATER -> Icons.Filled.WaterDrop
  HabitIconType.MEDITATE -> Icons.Filled.SelfImprovement
  HabitIconType.CODE -> Icons.Filled.LaptopMac
  HabitIconType.PRAY -> Icons.Filled.VolunteerActivism
  HabitIconType.SLEEP -> Icons.Filled.Bedtime
}

fun TimeOfDaySlot.toVector(): ImageVector = when (this) {
  TimeOfDaySlot.PAGI -> Icons.Filled.WbTwilight
  TimeOfDaySlot.SIANG -> Icons.Filled.WbSunny
  TimeOfDaySlot.SORE -> Icons.Filled.WbShade
  TimeOfDaySlot.MALAM -> Icons.Filled.NightsStay
}
