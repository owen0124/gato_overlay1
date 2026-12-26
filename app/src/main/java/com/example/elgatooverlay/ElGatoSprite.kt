package com.example.elgatooverlay

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint

object ElGatoSprite {

    private val COLOR_MAP = mapOf(
        '.' to Color.TRANSPARENT,
        'K' to Color.parseColor("#1A1A1A"), // Cat black fur / outline
        'W' to Color.parseColor("#FFFFFF"), // White fur / chest / paws
        'G' to Color.parseColor("#FFD700"), // Golden meme eyes
        'E' to Color.parseColor("#000000"), // Eye pupil
        'P' to Color.parseColor("#FFB6C1"), // Pink ears / nose
        'R' to Color.parseColor("#E53935"), // Red gift box
        'Y' to Color.parseColor("#FFD700"), // Yellow ribbon
        'B' to Color.parseColor("#00BCD4")  // Blue gift bow
    )

    private val FRAME_RIGHT_1 = arrayOf(
        ". . . K K . . . . K K . . . . .",
        ". . K P P K . . K P P K . . . .",
        ". K K K K K K K K K K K K . . .",
        ". K W W K K K K W W K K K . . .",
        ". K G G W K K G G W K K K K . .",
        ". K G E W K K G E W K K K K K .",
        ". K K K P K K K K K K K K K K .",
        ". . K W W W W W W K K K K K K .",
        ". . . K K K K K K K K K K K K .",
        ". . . K K W W W K K K K K K K K",
        ". . . K K W W W K K K K K K K K",
        ". . . K K W W W K K K K K K K K",
        ". . . K K K K K K K K K K . K K",
        ". . . K W W K . . K W W K . K K",
        ". . . K W W K . . K W W K . . .",
        ". . . K K K K . . K K K K . . ."
    )

    private val FRAME_RIGHT_2 = arrayOf(
        ". . . K K . . . . K K . . . . .",
        ". . K P P K . . K P P K . . . .",
        ". K K K K K K K K K K K K . . .",
        ". K W W K K K K W W K K K . . .",
        ". K G G W K K G G W K K K K . .",
        ". K G E W K K G E W K K K K K .",
        ". K K K P K K K K K K K K K K .",
        ". . K W W W W W W K K K K K K .",
        ". . . K K K K K K K K K K K K .",
        ". . . K K W W W K K K K K K K K",
        ". . . K K W W W K K K K K K K K",
        ". . . K K W W W K K K K K K K K",
        ". . . . K K K K K K K K K K K .",
        ". . . K W W K . . . K W W K . .",
        ". . K W W K . . . . K W W K . .",
        ". . K K K K . . . . K K K K . ."
    )

    private val FRAME_GIFT = arrayOf(
        ". . . . . R R Y R R . . . . . .",
        ". . . . . R R Y R R . . . . . .",
        ". . . . . Y Y B Y Y . . . . . .",
        ". . . . . R R Y R R . . . . . .",
        ". . . . . R R Y R R . . . . . .",
        ". . . K K . . . . K K . . . . .",
        ". . K P P K . . K P P K . . . .",
        ". K K K K K K K K K K K K . . .",
        ". K G G W K K G G W K K K . . .",
        ". K G E W K K G E W K K K . . .",
        ". . K W W P W W K K K K . . . .",
        ". . K W W W W W K W W K . . . .",
        ". . . K K W W W K K K K . . . .",
        ". . . K K W W W K K K K . . . .",
        ". . . K W W K K W W K . . . . .",
        ". . . K K K K K K K K . . . . ."
    )

    fun createBitmap(grid: Array<String>, targetSize: Int): Bitmap {
        val rows = grid.size
        val cols = grid[0].split(" ").size
        val rawBitmap = Bitmap.createBitmap(cols, rows, Bitmap.Config.ARGB_8888)

        for (y in 0 until rows) {
            val tokens = grid[y].trim().split(" ")
            for (x in 0 until cols) {
                val char = if (x < tokens.size) tokens[x].firstOrNull() ?: '.' else '.'
                val color = COLOR_MAP[char] ?: Color.TRANSPARENT
                rawBitmap.setPixel(x, y, color)
            }
        }

        return Bitmap.createScaledBitmap(rawBitmap, targetSize, targetSize, false)
    }

    fun flipHorizontally(bitmap: Bitmap): Bitmap {
        val matrix = Matrix().apply { postScale(-1f, 1f, bitmap.width / 2f, bitmap.height / 2f) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, false)
    }

    fun getWalkRightBitmaps(size: Int): List<Bitmap> {
        return listOf(
            createBitmap(FRAME_RIGHT_1, size),
            createBitmap(FRAME_RIGHT_2, size)
        )
    }

    fun getWalkLeftBitmaps(size: Int): List<Bitmap> {
        return getWalkRightBitmaps(size).map { flipHorizontally(it) }
    }

    fun getGiftBitmap(size: Int): Bitmap {
        return createBitmap(FRAME_GIFT, size)
    }
}
