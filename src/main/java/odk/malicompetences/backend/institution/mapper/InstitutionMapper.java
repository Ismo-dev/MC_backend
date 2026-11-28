package odk.malicompetences.backend.institution.mapper;

import odk.malicompetences.backend.competence.entity.DomeNode;
import odk.malicompetences.backend.institution.dto.InstitutionDtos.CompetenceOption;
import odk.malicompetences.backend.institution.dto.InstitutionDtos.LigneSkillsGap;
import odk.malicompetences.backend.institution.dto.InstitutionIndicateurResponse;
import odk.malicompetences.backend.institution.service.IndicateurCalculService;
import odk.malicompetences.backend.territoire.entity.Territoire;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class InstitutionMapper {

    public LigneSkillsGap ligne(IndicateurCalculService.Ligne l) {
        Territoire t = l.territoire();
        return new LigneSkillsGap(l.noeud().getId(), l.noeud().getNom(),
                t == null ? null : t.getId(), t == null ? null : t.getCodeStable(),
                t == null ? "Mali (national)" : t.getNom(),
                l.offre(), l.demande(), l.ecart(), l.noeud().niveauDome(), l.noeud().getCode());
    }

    /** Option de liste : « code nom » pour un nœud DOME codé, sinon le nom seul. */
    public CompetenceOption option(DomeNode n) {
        return new CompetenceOption(n.getId(), n.getCode() == null ? n.getNom() : n.getCode() + " " + n.getNom());
    }

    public CompetenceOption optionParNom(DomeNode n) {
        return new CompetenceOption(n.getId(), n.getNom());
    }

    /** Export CSV agrégé (en-tête compris), protégé contre l'injection de formules dans les tableurs. */
    public String csv(List<InstitutionIndicateurResponse> rows) {
        StringBuilder csv = new StringBuilder("﻿regionCode,regionNom,competenceId,competenceNom,periodeDebut,periodeFin,offre,demande,ecart,statutConfidentialite,motifMasquage\r\n");
        for (InstitutionIndicateurResponse r : rows) {
            csv.append(cellule(r.regionCode())).append(',')
                    .append(cellule(r.regionNom())).append(',')
                    .append(cellule(r.competenceId().toString())).append(',')
                    .append(cellule(r.competenceNom())).append(',')
                    .append(cellule(String.valueOf(r.periodeDebut()))).append(',')
                    .append(cellule(String.valueOf(r.periodeFin()))).append(',')
                    .append(r.offre() == null ? "" : r.offre()).append(',')
                    .append(r.demande() == null ? "" : r.demande()).append(',')
                    .append(r.ecart() == null ? "" : r.ecart()).append(',')
                    .append(cellule(r.statutConfidentialite())).append(',')
                    .append(cellule(r.motifMasquage())).append("\r\n");
        }
        return csv.toString();
    }

    private static String cellule(String value) {
        if (value == null) return "";
        String safe = value.replace("\r", " ").replace("\n", " ");
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) safe = "'" + safe;
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
