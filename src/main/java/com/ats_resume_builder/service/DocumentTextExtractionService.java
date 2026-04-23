package com.ats_resume_builder.service;

import org.apache.tika.Tika;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

@Service
public class DocumentTextExtractionService {

    private final Tika tika = new Tika();

    public String extractText(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("resumeFile is required and cannot be empty");
        }

        try (InputStream inputStream = file.getInputStream()) {
            String text = tika.parseToString(inputStream);
            if (text == null || text.isBlank()) {
                throw new IllegalArgumentException("Could not extract text from resume file. Upload a readable PDF, DOC, or DOCX file.");
            }
            return text;
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException("Failed to parse resume file. Upload a valid PDF, DOC, or DOCX file.", ex);
        }
    }
}
