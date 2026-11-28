package odk.malicompetences.backend.portfolio.dto;

import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;

/** Média servi par lien signé, avec la durée de cache restante. */
public record FichierMediaSigne(String nom, Resource contenu, MediaType typeContenu, long secondesRestantes) {
}
