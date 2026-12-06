package fr.carte.back.dto;

import java.util.List;

public record FeatureCollectionDto(String type, List<FeatureDto> features) {

	public static FeatureCollectionDto of(List<FeatureDto> features) {
		return new FeatureCollectionDto("FeatureCollection", features);
	}
}
