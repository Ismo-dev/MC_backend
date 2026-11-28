package odk.malicompetences.backend.common.dto;

import java.time.Instant;

/** Lien signé temporaire vers une ressource (cahier des charges v2.0, §5). */
public record LienSigne(String url, Instant expireLe) {
}
