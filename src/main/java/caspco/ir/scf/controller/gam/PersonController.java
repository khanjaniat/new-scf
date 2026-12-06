package caspco.ir.scf.controller.gam;

import caspco.ir.scf.dto.gam.person.GamGetPersonRequest;
import caspco.ir.scf.dto.gam.person.GetPersonData;
import caspco.ir.scf.service.gam.person.service.GamPersonCreationService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/gam/v2/person")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin("*")
public class PersonController {

    private final GamPersonCreationService gamPersonCreationService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "دریافت اطلاعات اشخاص")
    public ResponseEntity<GetPersonData> getPerson(@Valid @RequestBody GamGetPersonRequest request) {
        return ResponseEntity.ok(gamPersonCreationService.getPerson(request));
    }
}
