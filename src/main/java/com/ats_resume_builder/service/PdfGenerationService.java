package com.ats_resume_builder.service;

import com.ats_resume_builder.model.Certification;
import com.ats_resume_builder.model.Education;
import com.ats_resume_builder.model.Experience;
import com.ats_resume_builder.model.Resume;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.properties.TextAlignment;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.Locale;

@Service
public class PdfGenerationService {

    public byte[] generateAtsPdf(Resume resume) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try (PdfWriter writer = new PdfWriter(out);
             PdfDocument pdf = new PdfDocument(writer);
             Document document = new Document(pdf)) {

            String templateId = normalizeTemplateId(resume.getTemplateId());

            addHeader(document, resume, templateId);

            if (hasText(resume.getProfessionalSummary())) {
                addSectionTitle(document, "Professional Summary", templateId);
                document.add(new Paragraph(resume.getProfessionalSummary()));
            }

            if (resume.getExperiences() != null && !resume.getExperiences().isEmpty()) {
                addSectionTitle(document, "Professional Experience", templateId);
                for (Experience exp : resume.getExperiences()) {
                    String titleLine = joinParts(exp.getJobTitle(), exp.getCompany(), " at ");
                    if (hasText(titleLine)) {
                        document.add(new Paragraph(titleLine).setBold());
                    }

                    String dateLine = joinParts(exp.getStartDate(), exp.getEndDate(), " - ");
                    if (hasText(dateLine)) {
                        document.add(new Paragraph(dateLine).setItalic());
                    }

                    if (hasText(exp.getDescription())) {
                        document.add(new Paragraph(exp.getDescription()));
                    }
                    document.add(new Paragraph(" "));
                }
            }

            if (resume.getEducations() != null && !resume.getEducations().isEmpty()) {
                addSectionTitle(document, "Education", templateId);
                for (Education education : resume.getEducations()) {
                    String titleLine = joinParts(education.getDegree(), education.getInstitution(), " - ");
                    if (hasText(titleLine)) {
                        document.add(new Paragraph(titleLine).setBold());
                    }

                    String detailsLine = joinParts(education.getFieldOfStudy(), joinParts(education.getStartDate(), education.getEndDate(), " - "), " | ");
                    if (hasText(detailsLine)) {
                        document.add(new Paragraph(detailsLine).setItalic());
                    }

                    if (hasText(education.getDescription())) {
                        document.add(new Paragraph(education.getDescription()));
                    }
                    document.add(new Paragraph(" "));
                }
            }

            if (resume.getCertifications() != null && !resume.getCertifications().isEmpty()) {
                addSectionTitle(document, "Certifications", templateId);
                for (Certification certification : resume.getCertifications()) {
                    String certLine = joinParts(certification.getName(), certification.getIssuer(), " - ");
                    if (hasText(certLine)) {
                        document.add(new Paragraph(certLine).setBold());
                    }

                    String detailsLine = joinParts(certification.getIssueDate(), certification.getCredentialId(), " | Credential ID: ");
                    if (hasText(detailsLine)) {
                        document.add(new Paragraph(detailsLine));
                    }
                }
            }

            if (resume.getSkills() != null && !resume.getSkills().isEmpty()) {
                addSectionTitle(document, "Technical Skills", templateId);
                document.add(new Paragraph(String.join(", ", resume.getSkills())));
            }

            if (resume.getAchievements() != null && !resume.getAchievements().isEmpty()) {
                addSectionTitle(document, "Achievements", templateId);
                for (String achievement : resume.getAchievements()) {
                    if (hasText(achievement)) {
                        document.add(new Paragraph("- " + achievement));
                    }
                }
            }

            if (resume.getHobbies() != null && !resume.getHobbies().isEmpty()) {
                addSectionTitle(document, "Hobbies", templateId);
                document.add(new Paragraph(String.join(", ", resume.getHobbies())));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return out.toByteArray();
    }

    private void addHeader(Document document, Resume resume, String templateId) {
        String name = hasText(resume.getFullName()) ? resume.getFullName() : "Applicant Name";
        String contactLine = joinParts(
                resume.getEmail(),
                joinParts(resume.getPhone(), resume.getLinkedinUrl(), " | "),
                " | "
        );

        Paragraph nameParagraph = new Paragraph(name).setBold();
        Paragraph contactParagraph = new Paragraph(hasText(contactLine) ? contactLine : "No contact information provided");

        switch (templateId) {
            case "classic" -> {
                nameParagraph.setFontSize(16);
                contactParagraph.setFontSize(10);
            }
            case "executive" -> {
                nameParagraph.setFontSize(20).setTextAlignment(TextAlignment.CENTER);
                contactParagraph.setFontSize(10).setTextAlignment(TextAlignment.CENTER);
            }
            default -> {
                nameParagraph.setFontSize(18);
                contactParagraph.setFontSize(10);
            }
        }

        document.add(nameParagraph);
        document.add(contactParagraph);
    }

    private void addSectionTitle(Document document, String title, String templateId) {
        Paragraph sectionTitle = new Paragraph("\n" + title).setBold();
        switch (templateId) {
            case "classic" -> sectionTitle.setFontSize(11);
            case "executive" -> sectionTitle.setFontSize(13).setTextAlignment(TextAlignment.LEFT);
            default -> sectionTitle.setFontSize(12);
        }
        document.add(sectionTitle);
    }

    private String normalizeTemplateId(String templateId) {
        if (!hasText(templateId)) {
            return "modern";
        }

        String normalized = templateId.trim().toLowerCase(Locale.ROOT);
        if (normalized.equals("classic") || normalized.equals("executive") || normalized.equals("modern")) {
            return normalized;
        }
        return "modern";
    }

    private String joinParts(String left, String right, String separator) {
        String safeLeft = hasText(left) ? left.trim() : "";
        String safeRight = hasText(right) ? right.trim() : "";

        if (!safeLeft.isEmpty() && !safeRight.isEmpty()) {
            return safeLeft + separator + safeRight;
        }
        if (!safeLeft.isEmpty()) {
            return safeLeft;
        }
        return safeRight;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}