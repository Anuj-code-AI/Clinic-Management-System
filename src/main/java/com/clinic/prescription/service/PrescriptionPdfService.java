package com.clinic.prescription.service;

import com.clinic.common.time.TimeProvider;
import com.clinic.exception.exceptions.ResourceNotFoundException;
import com.clinic.prescription.entity.Prescription;
import com.clinic.prescription.entity.PrescriptionItem;
import com.clinic.prescription.enums.PrescriptionStatus;
import com.clinic.prescription.repository.PrescriptionRepository;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PrescriptionPdfService {

    private final PrescriptionRepository prescriptionRepository;
    private final TimeProvider timeProvider;

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy");

    @Transactional(readOnly = true)
    public byte[] generatePdf(UUID prescriptionId) {

        Prescription prescription = prescriptionRepository
                .findDetailedById(prescriptionId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Prescription not found"));

        if (prescription.getStatus() != PrescriptionStatus.FINALIZED) {
            throw new IllegalStateException(
                    "Only finalized prescriptions can be downloaded"
            );
        }

        List<String> lines = buildLines(prescription);

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            float y = 790;

            PDPageContentStream stream =
                    new PDPageContentStream(document, page);

            for (String line : lines) {
                if (y < 55) {
                    stream.close();

                    page = new PDPage(PDRectangle.A4);
                    document.addPage(page);
                    stream = new PDPageContentStream(document, page);
                    y = 790;
                }

                stream.beginText();
                stream.setFont(
                        line.startsWith("PRESCRIPTION")
                                ? PDType1Font.HELVETICA_BOLD
                                : PDType1Font.HELVETICA,
                        line.startsWith("PRESCRIPTION") ? 16 : 10
                );
                stream.newLineAtOffset(50, y);
                stream.showText(toPdfText(line));
                stream.endText();

                y -= line.isBlank() ? 10 : 18;
            }

            stream.close();

            document.save(output);
            return output.toByteArray();

        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Could not generate prescription PDF", ex
            );
        }
    }

    private List<String> buildLines(Prescription p) {
        List<String> lines = new ArrayList<>();

        lines.add("PRESCRIPTION");
        lines.add("");
        lines.add("Patient: " + p.getPatientNameSnapshot());
        lines.add("Phone: " + p.getPatientPhoneSnapshot());
        lines.add("Doctor: " + p.getDoctorNameSnapshot());
        lines.add("Date: " + DATE_FORMAT.withZone(timeProvider.zoneId()).format(p.getFinalizedAt()));
        lines.add("");

        lines.add("Diagnosis:");
        lines.add(valueOrDash(p.getDiagnosis()));
        lines.add("");

        lines.add("Medicines:");

        int index = 1;
        for (PrescriptionItem item : p.getItems()) {
            lines.add(index++ + ". " + item.getMedicineName());
            lines.add("   Dosage: " + item.getDosage());
            lines.add("   Frequency: " + item.getFrequency());
            lines.add("   Duration: " +
                    (item.getDurationDays() == null
                            ? "As directed"
                            : item.getDurationDays() + " days"));
            lines.add("   Quantity: " + item.getQuantity());

            if (item.getInstructions() != null
                    && !item.getInstructions().isBlank()) {
                lines.add("   Instructions: " + item.getInstructions());
            }

            lines.add("");
        }

        lines.add("Additional notes:");
        lines.add(valueOrDash(p.getNotes()));
        lines.add("");

        if (p.getFollowUpDate() != null) {
            lines.add("Follow-up date: " + p.getFollowUpDate());
        }

        lines.add("");
        lines.add("This prescription was digitally generated by the clinic.");

        return lines;
    }

    private String valueOrDash(String value) {
        return value == null || value.isBlank() ? "-" : value.trim();
    }

    private String toPdfText(String value) {
        // PDFBox built-in Helvetica uses WinAnsi encoding.
        // Replace unsupported characters rather than failing generation.
        return value.replaceAll("[^\\x20-\\x7E\\u00A0-\\u00FF]", "?");
    }
}