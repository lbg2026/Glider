package com.example.isobox

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.min
import kotlin.random.Random

class LifeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val forumNames = arrayOf(
        "吾爱破解", "看雪论坛", "安全客", "安全内参",
        "先知社区", "漏洞盒子", "FreeBuf"
    )

    private val cellSize = 8f
    private var cols = 0
    private var rows = 0

    private var grid = Array(0) { BooleanArray(0) }
    private var next = Array(0) { BooleanArray(0) }
    private var prev = Array(0) { BooleanArray(0) }
    private var trail = Array(0) { IntArray(0) }

    private var targetAllForums = Array(0) { BooleanArray(0) }
    private var targetHeart = Array(0) { BooleanArray(0) }

    private enum class Phase { RANDOM, FORUMS, SCATTER, HEART }
    private var phase = Phase.RANDOM
    private var phaseTick = 0

    private data class Particle(
        var x: Float, var y: Float,
        var vx: Float, var vy: Float,
        var life: Int, var maxLife: Int, var color: Int
    )
    private val particles = mutableListOf<Particle>()

    private val alivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00E5A0"); style = Paint.Style.FILL
    }
    private val heartPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF3B5C"); style = Paint.Style.FILL
    }
    private val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2A2A2A"); style = Paint.Style.STROKE; strokeWidth = 0.6f
    }
    private val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private val handler = Handler(Looper.getMainLooper())
    private var running = false

    private val tickRunnable = object : Runnable {
        override fun run() {
            step()
            invalidate()
            if (running) handler.postDelayed(this, 80)
        }
    }

    init {
        isClickable = true
        isFocusable = true
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        cols = (w / cellSize).toInt().coerceAtLeast(1)
        rows = (h / cellSize).toInt().coerceAtLeast(1)
        grid = Array(rows) { BooleanArray(cols) }
        next = Array(rows) { BooleanArray(cols) }
        prev = Array(rows) { BooleanArray(cols) }
        trail = Array(rows) { IntArray(cols) }

        targetAllForums = buildAllForumsTarget()
        targetHeart = buildHeartTarget()

        seedRandom()
        phase = Phase.RANDOM
        phaseTick = 0
        particles.clear()
    }

    private fun buildAllForumsTarget(): Array<BooleanArray> {
        val target = Array(rows) { BooleanArray(cols) }
        val bmp = Bitmap.createBitmap(cols, rows, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.BLACK)

        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }

        val lineCount = forumNames.size
        val lineHeight = rows / (lineCount + 1).toFloat()
        val fontSize = min(lineHeight * 0.7f, cols * 0.12f)
        p.textSize = fontSize

        for (i in forumNames.indices) {
            val text = forumNames[i]
            val y = lineHeight * (i + 1) - (p.descent() + p.ascent()) / 2f
            val x = cols / 2f
            c.drawText(text, x, y, p)
        }

        val px = IntArray(cols * rows)
        bmp.getPixels(px, 0, cols, 0, 0, cols, rows)
        for (r in 0 until rows) {
            for (cc in 0 until cols) {
                val color = px[r * cols + cc]
                val brightness = (Color.red(color) + Color.green(color) + Color.blue(color)) / 3
                target[r][cc] = brightness > 128
            }
        }
        bmp.recycle()
        return target
    }

    private fun buildHeartTarget(): Array<BooleanArray> {
        val target = Array(rows) { BooleanArray(cols) }
        val cx = cols / 2f
        val cy = rows / 2f
        val scale = min(cols, rows) * 0.085f
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val x = (c - cx) / scale
                val y = (cy - r) / scale
                val a = x * x + y * y - 1f
                val v = a * a * a - x * x * y * y * y
                if (v <= 0f) target[r][c] = true
            }
        }
        return target
    }

    private fun seedRandom() {
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                grid[r][c] = Random.nextFloat() < 0.12f
                trail[r][c] = 0
            }
        }
    }

    private fun clearGrid() {
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                grid[r][c] = false
                trail[r][c] = 0
            }
        }
    }

    private fun spawnDeathParticles(r: Int, c: Int) {
        val cx = c * cellSize + cellSize / 2
        val cy = r * cellSize + cellSize / 2
        repeat(Random.nextInt(2, 5)) {
            val angle = Random.nextFloat() * Math.PI * 2
            val speed = Random.nextFloat() * 3f + 1f
            particles.add(Particle(
                x = cx, y = cy,
                vx = (Math.cos(angle) * speed).toFloat(),
                vy = (Math.sin(angle) * speed).toFloat(),
                life = Random.nextInt(15, 30), maxLife = 30,
                color = if (phase == Phase.HEART) Color.parseColor("#FF6B8A") else Color.parseColor("#00E5A0")
            ))
        }
    }

    private fun spawnBirthParticles(r: Int, c: Int) {
        particles.add(Particle(
            x = c * cellSize + cellSize / 2, y = r * cellSize + cellSize / 2,
            vx = 0f, vy = 0f, life = 10, maxLife = 10, color = Color.WHITE
        ))
    }

    private fun updateParticles() {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.x += p.vx; p.y += p.vy; p.vy += 0.1f; p.life--
            if (p.life <= 0) it.remove()
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
            val c = (event.x / cellSize).toInt()
            val r = (event.y / cellSize).toInt()
            if (r in 0 until rows && c in 0 until cols) {
                spawnGlider(r, c)
                spawnBirthParticles(r, c)
                invalidate()
            }
            return true
        }
        return super.onTouchEvent(event)
    }

    private fun spawnGlider(r: Int, c: Int) {
        val glider = arrayOf(intArrayOf(0,1,0), intArrayOf(0,0,1), intArrayOf(1,1,1))
        for (dr in 0..2) for (dc in 0..2) {
            if (glider[dr][dc] == 1) {
                val nr = (r + dr) % rows; val nc = (c + dc) % cols
                grid[nr][nc] = true
            }
        }
    }

    private fun pullToTarget(target: Array<BooleanArray>, strength: Float) {
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (target[r][c]) {
                    if (Random.nextFloat() < strength) grid[r][c] = true
                } else {
                    if (grid[r][c] && Random.nextFloat() > strength * 0.15f) {
                        grid[r][c] = false
                    }
                }
            }
        }
    }

    private fun step() {
        phaseTick++

        for (r in 0 until rows) {
            System.arraycopy(grid[r], 0, prev[r], 0, cols)
        }

        when (phase) {
            Phase.RANDOM -> {
                lifeStep()
                if (phaseTick >= 20) {
                    phase = Phase.FORUMS
                    phaseTick = 0
                }
            }
            Phase.FORUMS -> {
                if (phaseTick <= 35) {
                    val strength = (phaseTick / 35f).coerceIn(0f, 0.95f)
                    lifeStep()
                    pullToTarget(targetAllForums, strength)
                } else {
                    pullToTarget(targetAllForums, 0.95f)
                }
                if (phaseTick >= 50) {
                    phase = Phase.SCATTER
                    phaseTick = 0
                }
            }
            Phase.SCATTER -> {
                lifeStep()
                if (phaseTick % 5 == 0) {
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            if (grid[r][c] && Random.nextFloat() < 0.3f) {
                                grid[r][c] = false
                            }
                        }
                    }
                }
                if (phaseTick >= 25) {
                    phase = Phase.HEART
                    phaseTick = 0
                    clearGrid()
                    seedRandom()
                }
            }
            Phase.HEART -> {
                if (phaseTick <= 30) {
                    val strength = (phaseTick / 30f).coerceIn(0f, 0.98f)
                    lifeStep()
                    pullToTarget(targetHeart, strength)
                } else {
                    pullToTarget(targetHeart, 0.98f)
                }
            }
        }

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val wasAlive = prev[r][c]
                val isAlive = grid[r][c]
                if (!wasAlive && isAlive && Random.nextFloat() < 0.08f) {
                    spawnBirthParticles(r, c)
                }
                if (wasAlive && !isAlive && Random.nextFloat() < 0.12f) {
                    spawnDeathParticles(r, c)
                }
                trail[r][c] = if (isAlive) 255 else (trail[r][c] - 4).coerceAtLeast(0)
            }
        }

        updateParticles()
    }

    private fun lifeStep() {
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val n = neighbors(r, c)
                val alive = grid[r][c]
                next[r][c] = when {
                    alive && (n == 2 || n == 3) -> true
                    !alive && n == 3 -> true
                    else -> false
                }
            }
        }
        val tmp = grid; grid = next; next = tmp

        var any = false
        outer@ for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (grid[r][c]) { any = true; break@outer }
            }
        }
        if (!any) seedRandom()
    }

    private fun neighbors(r: Int, c: Int): Int {
        var count = 0
        for (dr in -1..1) for (dc in -1..1) {
            if (dr == 0 && dc == 0) continue
            val nr = (r + dr + rows) % rows; val nc = (c + dc + cols) % cols
            if (grid[nr][nc]) count++
        }
        return count
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        var x = 0f
        while (x <= width) { canvas.drawLine(x, 0f, x, height.toFloat(), gridPaint); x += cellSize }
        var y = 0f
        while (y <= height) { canvas.drawLine(0f, y, width.toFloat(), y, gridPaint); y += cellSize }

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val t = trail[r][c]
                if (t > 0 && !grid[r][c]) {
                    val alpha = (t * 0.25f).toInt().coerceIn(0, 90)
                    trailPaint.color = Color.argb(alpha, 0, 180, 130)
                    canvas.drawRect(c * cellSize, r * cellSize, c * cellSize + cellSize, r * cellSize + cellSize, trailPaint)
                }
            }
        }

        val paint = if (phase == Phase.HEART && phaseTick > 20) heartPaint else alivePaint
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (grid[r][c]) {
                    canvas.drawRect(c * cellSize + 0.5f, r * cellSize + 0.5f, c * cellSize + cellSize - 0.5f, r * cellSize + cellSize - 0.5f, paint)
                }
            }
        }

        particles.forEach { p ->
            val alpha = (p.life * 255 / p.maxLife).coerceIn(0, 255)
            particlePaint.color = Color.argb(alpha, Color.red(p.color), Color.green(p.color), Color.blue(p.color))
            val radius = 1f + (p.life.toFloat() / p.maxLife) * 2f
            canvas.drawCircle(p.x, p.y, radius, particlePaint)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        running = true
        handler.postDelayed(tickRunnable, 300)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        running = false
        handler.removeCallbacks(tickRunnable)
    }
}