package mu.moristrails.feature.trails.domain

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteSimplifierTest {

    // Roughly Le Pouce trailhead; 1 m ≈ 0.000009 deg latitude.
    private val baseLat = -20.19
    private val baseLng = 57.53
    private val degPerMLat = 1.0 / 111_320.0
    private val degPerMLng = 1.0 / (111_320.0 * cos(Math.toRadians(baseLat)))

    private fun at(northM: Double, eastM: Double) =
        TrailPoint(baseLat + northM * degPerMLat, baseLng + eastM * degPerMLng)

    private fun distM(a: TrailPoint, b: TrailPoint): Double {
        val dy = (a.latitude - b.latitude) / degPerMLat
        val dx = (a.longitude - b.longitude) / degPerMLng
        return sqrt(dx * dx + dy * dy)
    }

    /** Distance from p to the nearest segment of the polyline, in metres. */
    private fun distToLine(p: TrailPoint, line: List<TrailPoint>): Double =
        line.zipWithNext().minOf { (a, b) ->
            val ax = a.longitude / degPerMLng; val ay = a.latitude / degPerMLat
            val bx = b.longitude / degPerMLng; val by = b.latitude / degPerMLat
            val px = p.longitude / degPerMLng; val py = p.latitude / degPerMLat
            val dx = bx - ax; val dy = by - ay
            val len = dx * dx + dy * dy
            val t = if (len == 0.0) 0.0 else (((px - ax) * dx + (py - ay) * dy) / len).coerceIn(0.0, 1.0)
            val cx = ax + t * dx - px; val cy = ay + t * dy - py
            sqrt(cx * cx + cy * cy)
        }

    @Test
    fun `fewer than three points are returned unchanged`() {
        val two = listOf(at(0.0, 0.0), at(100.0, 0.0))
        assertEquals(two, RouteSimplifier.simplify(two))
        assertEquals(emptyList<TrailPoint>(), RouteSimplifier.simplify(emptyList()))
    }

    @Test
    fun `straight line collapses to its two end points`() {
        val line = (0..500).map { at(it.toDouble(), 0.0) } // 500 m, a point every metre
        val result = RouteSimplifier.simplify(line)
        assertEquals(listOf(line.first(), line.last()), result)
    }

    @Test
    fun `first and last points are always kept`() {
        val path = (0..300).map { i -> at(i.toDouble(), 20 * sin(i / 30.0)) }
        val result = RouteSimplifier.simplify(path)
        assertEquals(path.first(), result.first())
        assertEquals(path.last(), result.last())
    }

    @Test
    fun `standing still jitter is removed`() {
        // 200 readings jittering within 1 m while the hiker waits, then walks 100 m.
        val jitter = (0 until 200).map { i -> at((i % 3) * 0.3, (i % 2) * 0.4) }
        val walk = (1..100).map { at(it.toDouble(), 0.0) }
        val result = RouteSimplifier.simplify(jitter + walk)
        assertTrue("expected jitter removed, got ${result.size} points", result.size <= 3)
    }

    @Test
    fun `corners of a switchback are preserved`() {
        // Zig-zag: 100 m north, 50 m east, 100 m south, 50 m east, 100 m north.
        val path = buildList {
            (0..100).forEach { add(at(it.toDouble(), 0.0)) }
            (1..50).forEach { add(at(100.0, it.toDouble())) }
            (1..100).forEach { add(at(100.0 - it, 50.0)) }
            (1..50).forEach { add(at(0.0, 50.0 + it)) }
            (1..100).forEach { add(at(it.toDouble(), 100.0)) }
        }
        val result = RouteSimplifier.simplify(path)
        val corners = listOf(at(100.0, 0.0), at(100.0, 50.0), at(0.0, 50.0), at(0.0, 100.0))
        corners.forEach { corner ->
            assertTrue(
                "corner $corner missing from $result",
                // Spacing filter keeps a point every >= 3 m, so the kept corner can be up to ~3 m off.
                result.any { distM(it, corner) <= 3.5 }
            )
        }
        assertEquals(6, result.size)
    }

    @Test
    fun `simplified route stays within tolerance of the recording and is much smaller`() {
        // ~5 km winding hike, a point every 1 m with small GPS noise.
        val random = java.util.Random(42)
        val path = (0..5000).map { i ->
            val t = i.toDouble()
            at(t * 0.6 + 40 * sin(t / 150), 30 * sin(t / 90) + t * 0.3 + random.nextGaussian() * 0.8)
        }
        val result = RouteSimplifier.simplify(path)

        assertTrue("expected big reduction, got ${result.size}", result.size < path.size / 10)
        val worst = path.maxOf { distToLine(it, result) }
        assertTrue("worst deviation $worst m exceeds tolerance", worst <= 4.0 + 3.0) // tolerance + spacing filter
    }

    @Test
    fun `four hour recording fits comfortably in a Firestore document`() {
        // Worst case: 1 point per second for 4 hours of steady walking.
        val path = (0 until 4 * 3600).map { i ->
            val t = i.toDouble()
            at(t * 0.8, 60 * sin(t / 200) + 25 * sin(t / 37))
        }
        val result = RouteSimplifier.simplify(path)
        // Each point is ~60 bytes in Firestore; stay far below the 1 MB doc limit.
        assertTrue("too many points: ${result.size}", result.size * 60 < 200_000)
    }
}
