package odk.malicompetences.backend.permission.mapper;

import odk.malicompetences.backend.permission.dto.PermissionDtos.PermissionAccordeeResponse;
import odk.malicompetences.backend.permission.dto.PermissionDtos.PermissionCatalogue;
import odk.malicompetences.backend.permission.entity.CodePermission;
import odk.malicompetences.backend.permission.entity.PermissionAccordee;
import org.springframework.stereotype.Component;

@Component
public class PermissionMapper {

    public PermissionCatalogue catalogue(CodePermission p) {
        return new PermissionCatalogue(p.code(), p.delegable());
    }

    public PermissionAccordeeResponse accordee(PermissionAccordee a) {
        return new PermissionAccordeeResponse(a.getId(), a.getPermission().code(), a.getOrganisationId(),
                a.getCentreId(), a.getMotif(), a.getAccordeeParId(), a.getAccordeeLe(), a.getRevoqueeParId(),
                a.getRevoqueeLe(), a.estActive());
    }
}
