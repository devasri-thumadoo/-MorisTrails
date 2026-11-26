package mu.moristrails.feature.auth.domain

data class AuthUser(
    val id: String,
    val email: String,
    val displayName: String
)
