package mu.moristrails.feature.chatbot.domain

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import mu.moristrails.feature.trails.domain.Trail
import mu.moristrails.feature.trails.domain.TrailRepository

/**
 * A small offline, rule-based Q&A engine. No network call and no API key: it
 * matches keywords in the user's message against a set of intents, and
 * answers using the app's own trail data whenever a trail is in context so
 * "how hard is this trail?" reflects that trail's real difficulty/distance/
 * elevation, not a generic canned answer.
 */
@Singleton
class ChatbotEngine @Inject constructor(
    private val trailRepository: TrailRepository
) {

    suspend fun answer(message: String, contextTrailId: String?): String {
        val text = message.lowercase().trim()
        val trail = contextTrailId?.let { trailRepository.getTrail(it) }

        return when {
            containsAny(text, "difficult", "hard", "easy", "moderate", "difficulty", "level") ->
                difficultyAnswer(trail)

            containsAny(text, "distance", "how long", "km", "kilomet", "far") ->
                distanceAnswer(trail)

            containsAny(text, "duration", "time", "hour", "minute") ->
                durationAnswer(trail)

            containsAny(text, "recommend", "suggest", "which trail", "best trail", "beginner") ->
                recommendationAnswer(text, trailRepository.observeTrails().first())

            containsAny(text, "safe", "safety", "danger", "risk") ->
                SAFETY_ANSWER

            containsAny(text, "equipment", "gear", "bring", "wear", "shoes", "water") ->
                EQUIPMENT_ANSWER

            containsAny(text, "history", "background", "about", "story") ->
                historyAnswer(trail)

            containsAny(text, "weather", "rain", "forecast") ->
                WEATHER_ADVICE_ANSWER

            containsAny(text, "hello", "hi", "hey") ->
                "Hi! I'm the MorisTrails hiking assistant. Ask me about a trail's difficulty, distance, safety tips, equipment, or hiking in Mauritius in general."

            else ->
                GENERIC_ANSWER
        }
    }

    private fun containsAny(text: String, vararg keywords: String) = keywords.any { text.contains(it) }

    private fun difficultyAnswer(trail: Trail?): String {
        if (trail == null) {
            return "Trail difficulty in MorisTrails ranges from Easy (flat, family-friendly paths) to Moderate (some elevation, uneven terrain) to Hard (steep, exposed sections needing good fitness). Open a trail and ask me again to get its exact rating."
        }
        return "${trail.name} is rated \"${trail.difficulty}\" with ${trail.elevationGainM} m of elevation gain, reaching ${trail.highestElevationM} m at its highest point."
    }

    private fun distanceAnswer(trail: Trail?): String {
        if (trail == null) {
            return "Tell me which trail you're asking about (open its details page and ask me from there) and I'll give you its exact distance."
        }
        return "${trail.name} is ${trail.distanceKm} km, typically taking around ${trail.durationLabel}."
    }

    private fun durationAnswer(trail: Trail?): String {
        if (trail == null) {
            return "Hike duration depends on the trail and your pace. Open a specific trail and ask me and I'll give you its typical duration."
        }
        return "${trail.name} usually takes about ${trail.durationLabel} at a normal hiking pace, covering ${trail.distanceKm} km."
    }

    private fun recommendationAnswer(text: String, trails: List<Trail>): String {
        val wantsEasy = containsAny(text, "beginner", "easy", "family")
        val candidates = if (wantsEasy) trails.filter { it.difficulty.equals("Easy", ignoreCase = true) } else trails

        val pick = candidates.maxByOrNull { it.popularityScore } ?: trails.maxByOrNull { it.popularityScore }

        return if (pick != null) {
            "I'd suggest \"${pick.name}\" in ${pick.location} — ${pick.difficulty}, ${pick.distanceKm} km, about ${pick.durationLabel}. You can find it in Explore."
        } else {
            "Check the Explore tab and filter by difficulty and location to find a trail that matches what you're looking for."
        }
    }

    private fun historyAnswer(trail: Trail?): String {
        if (trail == null) {
            return "Open a trail's details page and ask me about its history/background and I'll share what MorisTrails knows about it."
        }
        return trail.description.ifBlank { "No background information has been added for ${trail.name} yet." }
    }

    private companion object {
        const val SAFETY_ANSWER =
            "Hiking safety basics: tell someone your planned route and return time, carry enough water, avoid exposed ridgelines during thunderstorms, wear proper hiking shoes, and turn back if weather deteriorates. Use the hazard reports on each trail to check for recent trail conditions, and consider the calendar's weather warning before setting off."

        const val EQUIPMENT_ANSWER =
            "Recommended equipment for most Mauritius trails: sturdy closed hiking shoes, at least 1.5-2L of water, sun protection (hat, sunscreen), a light rain layer, a fully charged phone, and snacks. Harder trails (steep/exposed sections) also call for hiking poles and a basic first-aid kit."

        const val WEATHER_ADVICE_ANSWER =
            "Check the Weather card on a trail's details page before you go, and book your hike date on the calendar — MorisTrails will warn you if rain or storms are expected that day. Mauritius trails can get slippery and exposed ridgelines are risky in thunderstorms, so it's best to reschedule rather than push through poor conditions."

        const val GENERIC_ANSWER =
            "I can help with trail difficulty, distance and duration, safety tips, recommended equipment, trail history, weather advice, or a trail recommendation. What would you like to know?"
    }
}
