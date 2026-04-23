package com.ats_resume_builder.service;

import com.ats_resume_builder.model.Resume;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AtsScoringService {

    private static final int SUGGESTION_THRESHOLD = 80;

    private final OptimizationService optimizationService;

    public AtsScoringService(OptimizationService optimizationService) {
        this.optimizationService = optimizationService;
    }

    public int calculateScore(Resume resume) {
        int score = 0;

        // 1. Identity + Contact Info (25 points)
        if (hasText(resume.getFullName())) score += 5;
        if (resume.getEmail() != null && resume.getEmail().contains("@")) score += 8;
        if (resume.getPhone() != null && resume.getPhone().length() >= 10) score += 8;
        if (resume.getLinkedinUrl() != null && resume.getLinkedinUrl().contains("linkedin")) score += 4;

        // 2. Professional Summary Quality (15 points)
        if (hasText(resume.getProfessionalSummary())) {
            int summaryLength = resume.getProfessionalSummary().trim().length();
            if (summaryLength >= 120) score += 15;
            else if (summaryLength >= 60) score += 10;
            else if (summaryLength >= 30) score += 5;
        }

        // 3. Experience Depth (25 points)
        if (resume.getExperiences() != null && !resume.getExperiences().isEmpty()) {
            score += 15;
            // Check if descriptions are detailed
            long detailedExps = resume.getExperiences().stream()
                .filter(e -> e.getDescription() != null && e.getDescription().length() > 80)
                .count();
            score += Math.min((int) detailedExps * 5, 10);
        }

        // 4. Skills Count (15 points)
        if (resume.getSkills() != null) {
            int skillCount = resume.getSkills().size();
            if (skillCount >= 10) score += 15;
            else if (skillCount >= 6) score += 10;
            else if (skillCount >= 3) score += 6;
            else if (skillCount >= 1) score += 3;
        }

        // 5. Education section (8 points)
        if (resume.getEducations() != null && !resume.getEducations().isEmpty()) {
            score += 8;
        }

        // 6. Certifications section (5 points)
        if (resume.getCertifications() != null && !resume.getCertifications().isEmpty()) {
            score += 5;
        }

        // 7. Achievements + Hobbies (7 points)
        if (resume.getAchievements() != null && !resume.getAchievements().isEmpty()) {
            score += 5;
        }
        if (resume.getHobbies() != null && !resume.getHobbies().isEmpty()) {
            score += 2;
        }

        score = Math.min(score, 100);

        if (score < SUGGESTION_THRESHOLD) {
            resume.setImprovementSuggestions(new ArrayList<>(generateSuggestions(resume)));
        } else {
            resume.setImprovementSuggestions(new ArrayList<>());
        }

        return score;
    }

    public List<String> generateSuggestions(Resume resume) {
        try {
            return optimizationService.getResumeImprovementFeedback(resume);
        } catch (Exception ex) {
            return new ArrayList<>(List.of(
                    "Add quantifiable metrics to each achievement (for example, percentages, counts, or savings).",
                    "Incorporate missing keywords from your target job description into skills and experience.",
                    "Make the professional summary role-specific and highlight your strongest technical strengths."
            ));
        }
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}