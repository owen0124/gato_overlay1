package com.example.elgatooverlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import kotlin.math.abs

class ElGatoOverlayView(
    context: Context,
    private val onCatClick: () -> Unit,
    private val onClose: () -> Unit,
    private val onAppClick: (RecentAppInfo) -> Unit,
    private val onDragStart: () -> Unit,
    private val onDragMove: (dx: Int, dy: Int) -> Unit,
    private val onDragEnd: () -> Unit
) : FrameLayout(context) {

    val catImageView: ImageView

    // Containers
    private val menuContainer: LinearLayout
    private val giftContainer: LinearLayout
    private val tamagotchiContainer: LinearLayout
    private val wellbeingContainer: LinearLayout

    // Tamagotchi UI elements
    private val tamagotchiManager = TamagotchiManager(context)
    private val tvHungerStatus: TextView
    private val pbHunger: ProgressBar
    private val tvHappinessStatus: TextView
    private val pbHappiness: ProgressBar
    private val tvTamagotchiMood: TextView
    private val tvTamagotchiMessage: TextView

    // Wellbeing UI elements
    private val tvTotalScreenTime: TextView
    private val topAppsLayout: LinearLayout
    private val tvWellbeingCatMood: TextView

    // Gift UI elements
    private var currentAppInfo: RecentAppInfo? = null
    private val giftAppIconView: ImageView
    private val giftAppNameTextView: TextView

    private var initialTouchX = 0f
    private var initialTouchY = 0f
    private var isDragging = false

    init {
        clipChildren = false
        clipToPadding = false

        val dp = context.resources.displayMetrics.density
        val touchSlop = 8 * dp

        // -------------------------------------------------------------
        // 1. OPTION MENU CONTAINER
        // -------------------------------------------------------------
        menuContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            visibility = View.GONE
            setPadding((10 * dp).toInt(), (8 * dp).toInt(), (10 * dp).toInt(), (8 * dp).toInt())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F01A1A24"))
                setStroke((2 * dp).toInt(), Color.parseColor("#FFD700"))
                cornerRadius = 12 * dp
            }
        }

        val menuTitle = TextView(context).apply {
            text = "🐾 EL GATO MENU"
            setTextColor(Color.parseColor("#FFD700"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, (6 * dp).toInt())
        }
        menuContainer.addView(menuTitle)

        val btnMenuGift = createMenuButton("🎁 Present Gift")
        val btnMenuTamagotchi = createMenuButton("🎮 Tamagotchi Pet")
        val btnMenuWellbeing = createMenuButton("📊 Wellbeing Stats")
        val btnMenuClose = createMenuButton("✕ Close")

        menuContainer.addView(btnMenuGift)
        menuContainer.addView(btnMenuTamagotchi)
        menuContainer.addView(btnMenuWellbeing)
        menuContainer.addView(btnMenuClose)

        // -------------------------------------------------------------
        // 2. GIFT CONTAINER
        // -------------------------------------------------------------
        giftContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            visibility = View.GONE
            setPadding((10 * dp).toInt(), (8 * dp).toInt(), (10 * dp).toInt(), (8 * dp).toInt())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F01A1A24"))
                setStroke((2 * dp).toInt(), Color.parseColor("#FFD700"))
                cornerRadius = 12 * dp
            }
        }

        val giftHeader = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val giftTitle = TextView(context).apply {
            text = "🎁 Recent App Gift!"
            setTextColor(Color.parseColor("#FFD700"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
        }

        val giftCloseBtn = createCloseButton()
        giftCloseBtn.setOnClickListener {
            hideAllOverlays()
            onClose()
        }

        giftHeader.addView(giftTitle, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.START or Gravity.CENTER_VERTICAL })

        giftHeader.addView(giftCloseBtn, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL })

        giftContainer.addView(giftHeader)

        giftAppIconView = ImageView(context).apply {
            val iconSize = (44 * dp).toInt()
            layoutParams = LinearLayout.LayoutParams(iconSize, iconSize).apply {
                topMargin = (6 * dp).toInt()
                bottomMargin = (4 * dp).toInt()
                gravity = Gravity.CENTER_HORIZONTAL
            }
            scaleType = ImageView.ScaleType.FIT_CENTER
            setOnClickListener {
                currentAppInfo?.let { info -> onAppClick(info) }
            }
        }
        giftContainer.addView(giftAppIconView)

        giftAppNameTextView = TextView(context).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        giftContainer.addView(giftAppNameTextView)

        val giftHint = TextView(context).apply {
            text = "Tap app to open"
            setTextColor(Color.parseColor("#AAAAAA"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
            gravity = Gravity.CENTER
        }
        giftContainer.addView(giftHint)

        // -------------------------------------------------------------
        // 3. TAMAGOTCHI CONTAINER
        // -------------------------------------------------------------
        tamagotchiContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            visibility = View.GONE
            setPadding((12 * dp).toInt(), (10 * dp).toInt(), (12 * dp).toInt(), (10 * dp).toInt())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F0151821"))
                setStroke((2 * dp).toInt(), Color.parseColor("#00E676")) // Neon Green LCD retro vibe
                cornerRadius = 14 * dp
            }
        }

        val tamaHeader = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val tamaTitle = TextView(context).apply {
            text = "🎮 TAMAGOTCHI CAT"
            setTextColor(Color.parseColor("#00E676"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
        }

        val tamaCloseBtn = createCloseButton()
        tamaCloseBtn.setOnClickListener {
            hideAllOverlays()
            onClose()
        }

        tamaHeader.addView(tamaTitle, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.START or Gravity.CENTER_VERTICAL })

        tamaHeader.addView(tamaCloseBtn, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL })

        tamagotchiContainer.addView(tamaHeader)

        tvTamagotchiMood = TextView(context).apply {
            setTextColor(Color.parseColor("#FFD700"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, (4 * dp).toInt(), 0, (4 * dp).toInt())
        }
        tamagotchiContainer.addView(tvTamagotchiMood)

        // Hunger bar
        tvHungerStatus = TextView(context).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
        }
        pbHunger = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            layoutParams = LinearLayout.LayoutParams((140 * dp).toInt(), (10 * dp).toInt()).apply {
                bottomMargin = (4 * dp).toInt()
            }
            max = 100
            progressDrawable = GradientDrawable().apply {
                setColor(Color.parseColor("#FF9800"))
                cornerRadius = 5 * dp
            }
        }
        tamagotchiContainer.addView(tvHungerStatus)
        tamagotchiContainer.addView(pbHunger)

        // Happiness bar
        tvHappinessStatus = TextView(context).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
        }
        pbHappiness = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            layoutParams = LinearLayout.LayoutParams((140 * dp).toInt(), (10 * dp).toInt()).apply {
                bottomMargin = (6 * dp).toInt()
            }
            max = 100
            progressDrawable = GradientDrawable().apply {
                setColor(Color.parseColor("#E91E63"))
                cornerRadius = 5 * dp
            }
        }
        tamagotchiContainer.addView(tvHappinessStatus)
        tamagotchiContainer.addView(pbHappiness)

        tvTamagotchiMessage = TextView(context).apply {
            text = "Pet or feed El Gato!"
            setTextColor(Color.parseColor("#00E676"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            gravity = Gravity.CENTER
            setPadding(0, (2 * dp).toInt(), 0, (6 * dp).toInt())
        }
        tamagotchiContainer.addView(tvTamagotchiMessage)

        val tamaActionRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val btnFeed = createActionButton("🍖 Feed") {
            val msg = tamagotchiManager.feed()
            tvTamagotchiMessage.text = msg
            updateTamagotchiUI()
        }

        val btnPet = createActionButton("👋 Pet") {
            val msg = tamagotchiManager.pet()
            tvTamagotchiMessage.text = msg
            updateTamagotchiUI()
        }

        tamaActionRow.addView(btnFeed)
        tamaActionRow.addView(btnPet)
        tamagotchiContainer.addView(tamaActionRow)

        // -------------------------------------------------------------
        // 4. DIGITAL WELLBEING CONTAINER
        // -------------------------------------------------------------
        wellbeingContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            visibility = View.GONE
            setPadding((12 * dp).toInt(), (10 * dp).toInt(), (12 * dp).toInt(), (10 * dp).toInt())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F01C1A29"))
                setStroke((2 * dp).toInt(), Color.parseColor("#00SFFF".replace("S", "C"))) // Cyan pixel border
                cornerRadius = 14 * dp
            }
        }

        val wbHeader = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val wbTitle = TextView(context).apply {
            text = "🐱 WELLBEING LOG"
            setTextColor(Color.parseColor("#00E5FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
        }

        val wbCloseBtn = createCloseButton()
        wbCloseBtn.setOnClickListener {
            hideAllOverlays()
            onClose()
        }

        wbHeader.addView(wbTitle, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.START or Gravity.CENTER_VERTICAL })

        wbHeader.addView(wbCloseBtn, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT
        ).apply { gravity = Gravity.END or Gravity.CENTER_VERTICAL })

        wellbeingContainer.addView(wbHeader)

        tvTotalScreenTime = TextView(context).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, (6 * dp).toInt(), 0, (6 * dp).toInt())
        }
        wellbeingContainer.addView(tvTotalScreenTime)

        topAppsLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        wellbeingContainer.addView(topAppsLayout)

        tvWellbeingCatMood = TextView(context).apply {
            setTextColor(Color.parseColor("#FFD700"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, (6 * dp).toInt(), 0, 0)
        }
        wellbeingContainer.addView(tvWellbeingCatMood)

        // -------------------------------------------------------------
        // CAT SPRITE VIEW & TOUCH LISTENER
        // -------------------------------------------------------------
        catImageView = ImageView(context).apply {
            val catSize = (56 * dp).toInt()
            layoutParams = LinearLayout.LayoutParams(catSize, catSize).apply {
                gravity = Gravity.CENTER_HORIZONTAL
            }
            scaleType = ImageView.ScaleType.FIT_CENTER
            setOnClickListener {
                if (isAnyOverlayVisible()) {
                    hideAllOverlays()
                    onClose()
                } else {
                    showMenu()
                }
            }
            setOnTouchListener { v, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        isDragging = false
                        onDragStart()
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - initialTouchX).toInt()
                        val dy = (event.rawY - initialTouchY).toInt()
                        if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                            isDragging = true
                        }
                        if (isDragging) {
                            onDragMove(dx, dy)
                        }
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!isDragging) {
                            v.performClick()
                        } else {
                            onDragEnd()
                        }
                        true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        if (isDragging) {
                            onDragEnd()
                        }
                        true
                    }
                    else -> false
                }
            }
        }

        // Setup Main Vertical Container
        val mainVerticalLayout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            clipChildren = false
            clipToPadding = false
        }

        val overlayLayoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = (4 * dp).toInt() }

        mainVerticalLayout.addView(menuContainer, overlayLayoutParams)
        mainVerticalLayout.addView(giftContainer, overlayLayoutParams)
        mainVerticalLayout.addView(tamagotchiContainer, overlayLayoutParams)
        mainVerticalLayout.addView(wellbeingContainer, overlayLayoutParams)

        mainVerticalLayout.addView(catImageView, LinearLayout.LayoutParams(
            (56 * dp).toInt(),
            (56 * dp).toInt()
        ))

        addView(mainVerticalLayout)

        // Setup Menu Button Listeners
        btnMenuGift.setOnClickListener {
            hideAllOverlays()
            onCatClick() // Trigger gift presentation callback
        }

        btnMenuTamagotchi.setOnClickListener {
            hideAllOverlays()
            showTamagotchi()
        }

        btnMenuWellbeing.setOnClickListener {
            hideAllOverlays()
            showWellbeing()
        }

        btnMenuClose.setOnClickListener {
            hideAllOverlays()
            onClose()
        }
    }

    private fun createMenuButton(label: String): TextView {
        val dp = context.resources.displayMetrics.density
        return TextView(context).apply {
            text = label
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding((12 * dp).toInt(), (6 * dp).toInt(), (12 * dp).toInt(), (6 * dp).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = (4 * dp).toInt() }
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#33FFFFFF"))
                cornerRadius = 8 * dp
            }
        }
    }

    private fun createActionButton(label: String, onClick: () -> Unit): TextView {
        val dp = context.resources.displayMetrics.density
        return TextView(context).apply {
            text = label
            setTextColor(Color.BLACK)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding((10 * dp).toInt(), (5 * dp).toInt(), (10 * dp).toInt(), (5 * dp).toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = (6 * dp).toInt() }
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#00E676"))
                cornerRadius = 8 * dp
            }
            setOnClickListener { onClick() }
        }
    }

    private fun createCloseButton(): TextView {
        val dp = context.resources.displayMetrics.density
        return TextView(context).apply {
            text = " ✕ "
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            setPadding((6 * dp).toInt(), (2 * dp).toInt(), (6 * dp).toInt(), (2 * dp).toInt())
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#D32F2F"))
                cornerRadius = 10 * dp
            }
        }
    }

    fun showMenu() {
        hideAllOverlays()
        menuContainer.visibility = View.VISIBLE
    }

    fun showGift(appInfo: RecentAppInfo) {
        hideAllOverlays()
        currentAppInfo = appInfo
        giftAppIconView.setImageDrawable(appInfo.appIcon)
        giftAppNameTextView.text = appInfo.appName
        giftContainer.visibility = View.VISIBLE
    }

    fun showTamagotchi() {
        hideAllOverlays()
        updateTamagotchiUI()
        tamagotchiContainer.visibility = View.VISIBLE
    }

    fun showWellbeing() {
        hideAllOverlays()
        val stats = UsageStatsHelper.getTodayWellbeingStats(context)
        tvTotalScreenTime.text = "⏱️ Screen Time Today: ${stats.formattedTotalTime()}"

        topAppsLayout.removeAllViews()
        val dp = context.resources.displayMetrics.density

        if (stats.topApps.isEmpty()) {
            val emptyTv = TextView(context).apply {
                text = "No app stats recorded yet today."
                setTextColor(Color.parseColor("#AAAAAA"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            }
            topAppsLayout.addView(emptyTv)
        } else {
            stats.topApps.forEachIndexed { index, appStat ->
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, (2 * dp).toInt(), 0, (2 * dp).toInt())
                }

                val iconView = ImageView(context).apply {
                    val sz = (20 * dp).toInt()
                    layoutParams = LinearLayout.LayoutParams(sz, sz).apply { marginEnd = (6 * dp).toInt() }
                    setImageDrawable(appStat.appIcon)
                }

                val labelView = TextView(context).apply {
                    text = "${index + 1}. ${appStat.appName} - ${appStat.formattedDuration()}"
                    setTextColor(Color.WHITE)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                }

                row.addView(iconView)
                row.addView(labelView)
                topAppsLayout.addView(row)
            }
        }

        val totalHours = stats.totalScreenTimeMs / (1000 * 60 * 60)
        tvWellbeingCatMood.text = if (totalHours < 4) {
            "El Gato says: Great screen time balance today! 🐾"
        } else {
            "El Gato says: Time to take a cozy cat nap! 💤"
        }

        wellbeingContainer.visibility = View.VISIBLE
    }

    private fun updateTamagotchiUI() {
        val h = tamagotchiManager.hunger
        val hap = tamagotchiManager.happiness
        tvHungerStatus.text = "🍖 Hunger: $h%"
        pbHunger.progress = h
        tvHappinessStatus.text = "❤️ Happiness: $hap%"
        pbHappiness.progress = hap
        tvTamagotchiMood.text = tamagotchiManager.getMoodText()
    }

    fun hideAllOverlays() {
        menuContainer.visibility = View.GONE
        giftContainer.visibility = View.GONE
        tamagotchiContainer.visibility = View.GONE
        wellbeingContainer.visibility = View.GONE
        currentAppInfo = null
    }

    fun updateCatBitmap(bitmap: Bitmap, hue: Float) {
        catImageView.setImageBitmap(bitmap)
        val color = Color.HSVToColor(floatArrayOf(hue, 1.0f, 1.0f))
        catImageView.setColorFilter(color, PorterDuff.Mode.MULTIPLY)
    }

    fun isAnyOverlayVisible(): Boolean {
        return menuContainer.visibility == View.VISIBLE ||
                giftContainer.visibility == View.VISIBLE ||
                tamagotchiContainer.visibility == View.VISIBLE ||
                wellbeingContainer.visibility == View.VISIBLE
    }
}
