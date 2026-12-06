package fr.carte.back.dto;

public record TokenDto(String token, String type, long expiresIn) {
}
