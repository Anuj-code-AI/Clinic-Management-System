package com.clinic.prescription.controller;

import com.clinic.prescription.service.PrescriptionPdfLinkService;
import com.clinic.prescription.service.PrescriptionPdfService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/public/prescriptions")
public class PrescriptionPdfController {

    private final PrescriptionPdfService pdfService;
    private final PrescriptionPdfLinkService linkService;

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> download(
            @PathVariable UUID id,
            @RequestParam long expires,
            @RequestParam String signature
    ) {
        if (!linkService.isValid(id, expires, signature)) {
            return ResponseEntity.notFound().build();
        }

        byte[] pdf = pdfService.generatePdf(id);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .cacheControl(CacheControl.noStore())
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"prescription-" + id + ".pdf\""
                )
                .body(pdf);
    }
}