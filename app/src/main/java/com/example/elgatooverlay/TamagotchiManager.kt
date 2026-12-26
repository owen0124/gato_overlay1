package com.example.elgatooverlay

import android.content.Context
import android.content.SharedPreferences

class TamagotchiManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("tamagotchi_prefs", Context.MODE_PRIVATE)

    var hunger: Int
        get() {
            updateDecay()
            return prefs.getInt("hunger", 80)
        }
        private set(value) {
            prefs.edit().putInt("hunger", value.coerceIn(0, 100)).apply()
        }

    var happiness: Int
        get() {
            updateDecay()
            return prefs.getInt("happiness", 80)
        }
        private set(value) {
            prefs.edit().putInt("happiness", value.coerceIn(0, 100)).apply()
        }

    private var lastUpdate: Long
        get() = prefs.getLong("last_update", System.currentTimeMillis())
        set(value) = prefs.edit().putLong("last_update", value).apply()

    private fun updateDecay() {
        val now = System.currentTimeMillis()
        val elapsedHours = ((now - lastUpdate) / (1000 * 60 * 60)).toInt()
        if (elapsedHours > 0) {
            val currentHunger = prefs.getInt("hunger", 80)
            val currentHappiness = prefs.getInt("happiness", 80)

            val newHunger = (currentHunger - (elapsedHours * 10)).coerceIn(0, 100)
            val newHappiness = (currentHappiness - (elapsedHours * 8)).coerceIn(0, 100)

            prefs.edit()
                .putInt("hunger", newHunger)
                .putInt("happiness", newHappiness)
                .putLong("last_update", now)
                .apply()
        }
    }

    fun feed(): String {
        updateDecay()
        hunger = (hunger + 25).coerceAtMost(100)
        happiness = (happiness + 10).coerceAtMost(100)
        lastUpdate = System.currentTimeMillis()
        return when {
            hunger >= 90 -> "El Gato is stuffed and super happy! 🍖"
            else -> "Yum! El Gato loved the treat! 🍖"
        }
    }

    fun pet(): String {
        updateDecay()
        happiness = (happiness + 20).coerceAtMost(100)
        lastUpdate = System.currentTimeMillis()
        return when {
            happiness >= 90 -> "Purrrrr! El Gato adores you! ❤️"
            else -> "Purr! El Gato feels loved! ❤️"
        }
    }

    fun getMoodText(): String {
        val h = hunger
        val hap = happiness
        return when {
            h < 30 -> "El Gato is hungry! 😿"
            hap < 30 -> "El Gato is feeling lonely... 😿"
            hap > 80 && h > 80 -> "El Gato is thriving! 😸✨"
            else -> "El Gato is content. 😺"
        }
    }
}
