package odk.malicompetences.backend.talent.mapper;

import odk.malicompetences.backend.talent.entity.SuiviBesoinTalent;
import odk.malicompetences.backend.talent.dto.SuiviBesoinTalentRequest;
import odk.malicompetences.backend.talent.dto.SuiviBesoinTalentResponse;

import odk.malicompetences.backend.besoin.entity.Besoin;
import odk.malicompetences.backend.citoyen.entity.Citoyen;
import odk.malicompetences.backend.organisation.entity.Organisation;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Component
public class SuiviBesoinTalentMapper {

    public SuiviBesoinTalent toEntity(SuiviBesoinTalentRequest req, Organisation organisation, Besoin besoin, Citoyen citoyen) {
        if (req == null) return null;

        SuiviBesoinTalent suivi = new SuiviBesoinTalent();
        suivi.setOrganisation(organisation);
        suivi.setBesoin(besoin);
        suivi.setCitoyen(citoyen);
        suivi.setStatut(req.statut());

        // Score et détail : calculés par le serveur (MatchingService), jamais repris du client.
        suivi.setNoteInterne(req.noteInterne());

        LocalDateTime now = LocalDateTime.now();
        suivi.setDateCreation(now);
        suivi.setDateMiseAJour(now);

        return suivi;
    }

    public void updateEntity(SuiviBesoinTalentRequest req, SuiviBesoinTalent suivi) {
        if (req != null && suivi != null) {
            suivi.setStatut(req.statut());
            if (req.noteInterne() != null) suivi.setNoteInterne(req.noteInterne());
            suivi.setDateMiseAJour(LocalDateTime.now());
        }
    }

    public SuiviBesoinTalentResponse toResponse(SuiviBesoinTalent s) {
        if (s == null) return null;

        UUID orgId = s.getOrganisation() != null ? s.getOrganisation().getId() : null;
        UUID besoinId = s.getBesoin() != null ? s.getBesoin().getId() : null;
        String besoinTitre = s.getBesoin() != null ? s.getBesoin().getTitre() : null;
        UUID citoyenId = s.getCitoyen() != null ? s.getCitoyen().getId() : null;
        String citoyenNomComplet = s.getCitoyen() != null ? s.getCitoyen().getPrenom() + " " + s.getCitoyen().getNom() : null;

        // Conversion sécurisée de Double vers BigDecimal pour le Response
        BigDecimal scoreBd = s.getScoreCorrespondance() != null ? s.getScoreCorrespondance() : null;

        return new SuiviBesoinTalentResponse(
                s.getId(),
                orgId,
                besoinId,
                besoinTitre,
                citoyenId,
                citoyenNomComplet,
                s.getStatut(),
                scoreBd,
                s.getDetailsCorrespondance(),
                s.getNoteInterne(),
                s.getDateCreation(),
                s.getDateMiseAJour()
        );
    }
}