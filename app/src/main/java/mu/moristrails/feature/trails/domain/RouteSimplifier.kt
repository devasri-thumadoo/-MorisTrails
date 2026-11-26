package mu.moristrails.feature.trails.domain

import kotlin.math.cos
import kotlin.math.sqrt

/**
 * Cleans up a raw GPS recording before it is saved as a trail's official route.
 *
 * 1. Drops points closer than [minSpacingM] to the previous kept point (GPS jitter
 *    while standing still).
 * 2. Ramer-Douglas-Peucker simplification with [toleranceM]: removes points that
 *    barely change the shape of the line.
 *
 * Keeps the route small enough for a Firestore document (1 MB limit) and fast to
 * draw, while staying within a few metres of the recorded path.
 */
object RouteSimplifier {

    fun simplify(
        points: List<TrailPoint>,
        minSpacingM: Double = 3.0,
        toleranceM: Double = 4.0
    ): List<TrailPoint> {
        if (points.size < 3) return points

        // Project to a local flat plane in metres (accurate enough over a hike).
        val refLat = Math.toRadians(points.first().latitude)
        val mPerDegLat = 111_320.0
        val mPerDegLng = 111_320.0 * cos(refLat)

        fun x(p: TrailPoint) = p.longitude * mPerDegLng
        fun y(p: TrailPoint) = p.latitude * mPerDegLat

        fun dist(a: TrailPoint, b: TrailPoint): Double {
            val dx = x(a) - x(b)
            val dy = y(a) - y(b)
            return sqrt(dx * dx + dy * dy)
        }

        // Step 1: spacing filter (always keep the last point).
        val spaced = ArrayList<TrailPoint>(points.size)
        spaced += points.first()
        for (i in 1 until points.size - 1) {
            if (dist(points[i], spaced.last()) >= minSpacingM) spaced += points[i]
        }
        spaced += points.last()
        if (spaced.size < 3) return spaced

        // Step 2: iterative Ramer-Douglas-Peucker.
        fun perpendicular(p: TrailPoint, a: TrailPoint, b: TrailPoint): Double {
            val ax = x(a); val ay = y(a)
            val dx = x(b) - ax
            val dy = y(b) - ay
            val lenSq = dx * dx + dy * dy
            if (lenSq == 0.0) return dist(p, a)
            val t = (((x(p) - ax) * dx + (y(p) - ay) * dy) / lenSq).coerceIn(0.0, 1.0)
            val px = ax + t * dx - x(p)
            val py = ay + t * dy - y(p)
            return sqrt(px * px + py * py)
        }

        val keep = BooleanArray(spaced.size)
        keep[0] = true
        keep[spaced.lastIndex] = true
        val stack = ArrayDeque<Pair<Int, Int>>()
        stack.addLast(0 to spaced.lastIndex)

        while (stack.isNotEmpty()) {
            val (start, end) = stack.removeLast()
            var maxDist = 0.0
            var index = -1
            for (i in start + 1 until end) {
                val d = perpendicular(spaced[i], spaced[start], spaced[end])
                if (d > maxDist) {
                    maxDist = d
                    index = i
                }
            }
            if (index != -1 && maxDist > toleranceM) {
                keep[index] = true
                stack.addLast(start to index)
                stack.addLast(index to end)
            }
        }

        return spaced.filterIndexed { i, _ -> keep[i] }
    }
}
