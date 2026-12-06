package fr.carte.back.dto;

import java.util.Map;

public record FeatureDto(String type, CirconscriptionDto properties, Map<String, Object> geometry) {
}
