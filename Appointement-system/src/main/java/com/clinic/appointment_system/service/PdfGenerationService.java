package com.clinic.appointment_system.service;

import com.clinic.appointment_system.model.ClinicSettings;
import com.clinic.appointment_system.model.Doctor;
import com.clinic.appointment_system.model.Patient;
import com.clinic.appointment_system.model.Referral;
import com.clinic.appointment_system.model.ReferralType;
import com.lowagie.text.*;
import com.lowagie.text.Font; // Explicitly import com.lowagie.text.Font
import com.lowagie.text.Image; // Explicitly import com.lowagie.text.Image
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.awt.*; // For Color
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List; // Required for List

@Service
public class PdfGenerationService {

    @Autowired
    private ClinicSettingsService clinicSettingsService; // To fetch clinic details

    // Define some fonts
    private static final Font FONT_TITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.BLACK);
    private static final Font FONT_SUBTITLE = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, Color.DARK_GRAY);
    private static final Font FONT_HEADER_FOOTER = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY);
    private static final Font FONT_BOLD = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);
    private static final Font FONT_NORMAL = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.BLACK);
    private static final Font FONT_SMALL = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);


    public byte[] generateReferralLetterPdf(Referral referral) throws DocumentException, IOException {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4); // Standard A4 size
        PdfWriter writer = PdfWriter.getInstance(document, byteArrayOutputStream);

        // Basic MetaData
        document.addTitle("Referral Letter - " + referral.getPatient().getFirstName() + " " + referral.getPatient().getLastName());
        document.addSubject("Medical Referral");
        document.addAuthor(referral.getReferringDoctor().getFirstName() + " " + referral.getReferringDoctor().getLastName());
        document.addCreator("Clinic Appointment System");

        document.open();

        // --- Clinic Header ---
        // For simplicity, using placeholder clinic details.
        // In a real app, fetch from ClinicSettingsService or application.properties
        String clinicName = "Our Clinic"; // Placeholder
        String clinicAddress = "123 Health St, Wellness City, Metro Manila"; // Placeholder
        String clinicContact = "(02) 8888-7777 / contact@ourclinic.ph"; // Placeholder
        // Attempt to load logo
        try {
            ClassPathResource logoResource = new ClassPathResource("static/images/clinic-logo.png");
            if (logoResource.exists()) {
                Image logo = Image.getInstance(logoResource.getURL());
                logo.scaleToFit(100, 50); // Adjust size as needed
                logo.setAlignment(Element.ALIGN_CENTER);
                document.add(logo);
            }
        } catch (Exception e) {
            System.err.println("Clinic logo not found or error loading: " + e.getMessage());
            // Add a placeholder text if logo is not found
            Paragraph clinicNamePara = new Paragraph(clinicName, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, Color.BLUE));
            clinicNamePara.setAlignment(Element.ALIGN_CENTER);
            document.add(clinicNamePara);
        }


        Paragraph clinicAddressPara = new Paragraph(clinicAddress, FONT_SMALL);
        clinicAddressPara.setAlignment(Element.ALIGN_CENTER);
        document.add(clinicAddressPara);

        Paragraph clinicContactPara = new Paragraph(clinicContact, FONT_SMALL);
        clinicContactPara.setAlignment(Element.ALIGN_CENTER);
        document.add(clinicContactPara);
        document.add(new Paragraph("\n")); // Spacer


        // --- Letter Title ---
        Paragraph letterTitle = new Paragraph("REFERRAL LETTER", FONT_TITLE);
        letterTitle.setAlignment(Element.ALIGN_CENTER);
        document.add(letterTitle);
        document.add(new Paragraph("\n"));

        // --- Date of Referral ---
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("MMMM dd, yyyy");
        Paragraph datePara = new Paragraph("Date: " + referral.getReferralDate().format(dateFormatter), FONT_NORMAL);
        datePara.setAlignment(Element.ALIGN_RIGHT);
        document.add(datePara);
        document.add(new Paragraph("\n"));

        // --- Referred To Details (External Doctor) ---
        if (referral.getReferralType() == ReferralType.EXTERNAL) {
            document.add(new Paragraph("To:", FONT_BOLD));
            if (referral.getExternalDoctorName() != null && !referral.getExternalDoctorName().isEmpty()) {
                document.add(new Paragraph(referral.getExternalDoctorName(), FONT_NORMAL));
            }
            if (referral.getExternalDoctorSpecialization() != null && !referral.getExternalDoctorSpecialization().isEmpty()) {
                document.add(new Paragraph(referral.getExternalDoctorSpecialization(), FONT_NORMAL));
            }
            if (referral.getExternalClinicName() != null && !referral.getExternalClinicName().isEmpty()) {
                document.add(new Paragraph(referral.getExternalClinicName(), FONT_NORMAL));
            }
            if (referral.getExternalClinicAddress() != null && !referral.getExternalClinicAddress().isEmpty()) {
                document.add(new Paragraph(referral.getExternalClinicAddress(), FONT_NORMAL));
            }
            if (referral.getExternalClinicContact() != null && !referral.getExternalClinicContact().isEmpty()) {
                document.add(new Paragraph("Contact: " + referral.getExternalClinicContact(), FONT_NORMAL));
            }
            document.add(new Paragraph("\n"));
        }


        // --- Patient Details ---
        Patient patient = referral.getPatient();
        document.add(new Paragraph("Re: Patient Information", FONT_SUBTITLE));
        document.add(createKeyValueTable(List.of(
                "Full Name:", patient.getFirstName() + " " + patient.getLastName(),
                "Date of Birth:", patient.getDateOfBirth() != null ? patient.getDateOfBirth().format(dateFormatter) : "N/A",
                "Age:", patient.getAge() != null ? patient.getAge().toString() + " years" : "N/A",
                "Contact No:", patient.getPhoneNumber() != null ? patient.getPhoneNumber() : "N/A",
                "Email:", patient.getEmail() != null ? patient.getEmail() : "N/A"
        )));
        document.add(new Paragraph("\n"));


        // --- Salutation ---
        if (referral.getReferralType() == ReferralType.EXTERNAL && referral.getExternalDoctorName() != null) {
            String[] nameParts = referral.getExternalDoctorName().split(" ");
            String lastName = nameParts.length > 1 ? nameParts[nameParts.length - 1] : referral.getExternalDoctorName();
            document.add(new Paragraph("Dear Dr. " + lastName + ",", FONT_NORMAL));
        } else {
            document.add(new Paragraph("Dear Colleague,", FONT_NORMAL));
        }
        document.add(new Paragraph("\n"));

        // --- Reason for Referral ---
        document.add(new Paragraph("Reason for Referral:", FONT_BOLD));
        document.add(new Paragraph(referral.getReasonForReferral() != null ? referral.getReasonForReferral() : "N/A", FONT_NORMAL));
        document.add(new Paragraph("\n"));

        // --- Clinical Summary/History ---
        document.add(new Paragraph("Brief Clinical Summary / Relevant Findings:", FONT_BOLD));
        document.add(new Paragraph(referral.getClinicalSummaryForReferral() != null ? referral.getClinicalSummaryForReferral() : "N/A", FONT_NORMAL));
        document.add(new Paragraph("\n\n"));


        // --- Closing ---
        document.add(new Paragraph("Thank you for your attention to this patient.", FONT_NORMAL));
        document.add(new Paragraph("\nSincerely,", FONT_NORMAL));
        document.add(new Paragraph("\n\n\n")); // Space for signature

        // --- Referring Doctor Details ---
        Doctor referringDoctor = referral.getReferringDoctor();
        document.add(new Paragraph("____________________________", FONT_NORMAL)); // Signature line
        document.add(new Paragraph("Dr. " + referringDoctor.getFirstName() + " " + referringDoctor.getLastName(), FONT_BOLD));
        if (referringDoctor.getSpecialization() != null && !referringDoctor.getSpecialization().isEmpty()) {
            document.add(new Paragraph(referringDoctor.getSpecialization(), FONT_NORMAL));
        }
        if (referringDoctor.getLicenseNumber() != null && !referringDoctor.getLicenseNumber().isEmpty()) {
            document.add(new Paragraph("License No.: " + referringDoctor.getLicenseNumber(), FONT_NORMAL));
        }
        document.add(new Paragraph(clinicName, FONT_NORMAL)); // Referring clinic name
        // Add clinic contact for referring doctor if different or specific
        // document.add(new Paragraph("Contact: " + referringDoctor.getEmail(), FONT_NORMAL));


        // --- Footer (Optional - could be part of page events for more control) ---
        // For simplicity, adding as part of the main content flow
        Paragraph footer = new Paragraph("This is a confidential medical document. Generated on: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMMM dd, yyyy HH:mm")), FONT_HEADER_FOOTER);
        footer.setAlignment(Element.ALIGN_CENTER);
        // To position at bottom, more complex page event handling is needed.
        // For now, it will appear at the end of the content.
        // document.add(footer);

        document.close();
        return byteArrayOutputStream.toByteArray();
    }

    private PdfPTable createKeyValueTable(List<String> data) throws DocumentException {
        if (data.size() % 2 != 0) {
            throw new IllegalArgumentException("Data for key-value table must be in pairs.");
        }
        PdfPTable table = new PdfPTable(2); // 2 columns
        table.setWidthPercentage(100);
        table.setWidths(new float[]{1f, 3f}); // Key column narrower, Value column wider
        table.getDefaultCell().setBorder(Rectangle.NO_BORDER);
        table.getDefaultCell().setPaddingBottom(5);


        for (int i = 0; i < data.size(); i += 2) {
            PdfPCell keyCell = new PdfPCell(new Phrase(data.get(i), FONT_BOLD));
            keyCell.setBorder(Rectangle.NO_BORDER);
            keyCell.setPaddingBottom(4);
            table.addCell(keyCell);

            PdfPCell valueCell = new PdfPCell(new Phrase(data.get(i+1), FONT_NORMAL));
            valueCell.setBorder(Rectangle.NO_BORDER);
            valueCell.setPaddingBottom(4);
            table.addCell(valueCell);
        }
        return table;
    }
}