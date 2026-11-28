package odk.malicompetences.backend.territoire.controller;

import odk.malicompetences.backend.territoire.dto.TerritoireResponse;
import odk.malicompetences.backend.territoire.service.TerritoireService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/territoires")
public class TerritoireReferenceController {

    private final TerritoireService service;

    public TerritoireReferenceController(TerritoireService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('analytics:view_macro')")
    public List<TerritoireResponse> lister(@RequestParam(defaultValue = "REGION") String niveau) {
        return service.referentielCartographique(niveau);
    }

    @GetMapping("/code/{codeStable}")
    @PreAuthorize("hasAuthority('analytics:view_macro')")
    public TerritoireResponse parCode(@PathVariable String codeStable) {
        return service.parCodeStable(codeStable);
    }
}
