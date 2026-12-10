package ma.library.auth.dto;

public record TokenResponse(String accessToken, String tokenType, long expiresIn, String username, String role) {
}
