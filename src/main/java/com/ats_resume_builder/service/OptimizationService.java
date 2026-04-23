package com.ats_resume_builder.service;

import com.ats_resume_builder.model.Resume;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OptimizationService {

    private static final List<String> FALLBACK_SUGGESTIONS = List.of(
            "Add measurable outcomes to each experience bullet (percentages, counts, or revenue impact).",
            "Include missing role-relevant keywords from the job description in skills and experience sections.",
            "Strengthen the professional summary with target role, core stack, and years of experience."
    );

    private final ChatModel chatModel;
    private final ObjectMapper objectMapper;

    public OptimizationService(ChatModel chatModel, ObjectMapper objectMapper) {
        this.chatModel = chatModel;
        this.objectMapper = objectMapper;
    }

    public String optimizeBulletPoint(String rawText) {
        String prompt = """
            Act as a professional resume writer. 
            Rewrite the following task into a high-impact ATS bullet point:
            '%s'
            Rules:
            1. Use a strong action verb (e.g., Developed, Spearheaded, Optimized).
            2. Quantify the achievement if possible (use percentages or numbers).
            3. Keep it under 25 words.
            4. No first-person pronouns (No 'I' or 'Me').
            """.formatted(rawText);

        return chatModel.call(prompt);
    }

    public List<String> getResumeImprovementFeedback(Resume resume) {
        String prompt = """
            Analyze this resume data. Provide 3-5 specific, actionable bullet points to improve the ATS score (e.g., 'Add more metrics', 'Include missing keywords like AWS', 'Strengthen professional summary').
            Return only plain bullet points, one suggestion per line.

            Resume Data (JSON):
            %s
            """.formatted(toResumeJson(resume));

        String aiResponse = chatModel.call(prompt);
        List<String> suggestions = parseSuggestions(aiResponse);
        return ensureSuggestionCount(suggestions);
    }

    private String toResumeJson(Resume resume) {
        try {
            return objectMapper.writeValueAsString(resume);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize resume for AI analysis", e);
        }
    }

    private List<String> parseSuggestions(String aiResponse) {
        if (aiResponse == null || aiResponse.isBlank()) {
            return List.of();
        }

        List<String> suggestions = Arrays.stream(aiResponse.split("\\r?\\n"))
                .map(String::trim)
                .map(line -> line.replaceFirst("^[\\-*\\d\\.)\\s]+", "").trim())
                .filter(line -> !line.isBlank())
                .filter(line -> !line.endsWith(":"))
                .filter(line -> !line.toLowerCase().startsWith("here"))
                .distinct()
                .limit(5)
                .collect(Collectors.toList());

        if (suggestions.size() >= 3) {
            return suggestions;
        }

        return Arrays.stream(aiResponse.split("(?<=[.!?])\\s+"))
                .map(String::trim)
                .map(line -> line.replaceFirst("^[\\-*\\d\\.)\\s]+", "").trim())
                .filter(line -> !line.isBlank())
                .filter(line -> !line.endsWith(":"))
                .filter(line -> !line.toLowerCase().startsWith("here"))
                .distinct()
                .limit(5)
                .collect(Collectors.toList());
    }

    private List<String> ensureSuggestionCount(List<String> suggestions) {
        LinkedHashSet<String> merged = new LinkedHashSet<>();

        if (suggestions != null) {
            suggestions.stream()
                    .map(String::trim)
                    .filter(line -> !line.isBlank())
                    .forEach(merged::add);
        }

        FALLBACK_SUGGESTIONS.forEach(merged::add);

        return merged.stream()
                .limit(5)
                .collect(Collectors.toCollection(ArrayList::new));
    }
}