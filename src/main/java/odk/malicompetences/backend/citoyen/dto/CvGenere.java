package odk.malicompetences.backend.citoyen.dto;

/** CV PDF généré, prêt à télécharger. */
public record CvGenere(String fileName, byte[] content) {
}
