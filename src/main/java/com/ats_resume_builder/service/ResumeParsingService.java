package com.ats_resume_builder.service;

import com.ats_resume_builder.dto.CertificationDto;
import com.ats_resume_builder.dto.EducationDto;
import com.ats_resume_builder.dto.ExperienceDto;
import com.ats_resume_builder.dto.ParsedResumeDto;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class ResumeParsingService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("(?i)\\b[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}\\b");
    private static final Pattern PHONE_PATTERN = Pattern.compile("(?:(?:\\+?\\d{1,3}[\\s.-]?)?(?:\\(?\\d{3}\\)?[\\s.-]?\\d{3}[\\s.-]?\\d{4})|(?:\\+?\\d[\\d\\s().-]{8,}\\d))");
    private static final Pattern LINKEDIN_PATTERN = Pattern.compile("(?i)(https?://)?(www\\.)?linkedin\\.com/in/[A-Za-z0-9_\\-/%]+/?");
    private static final Pattern DATE_TOKEN_PATTERN = Pattern.compile("(?i)(\\d{4}-\\d{2}|(?:jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)[a-z]*\\s+\\d{4}|present|current)");
    private static final Pattern DATE_RANGE_LINE_PATTERN = Pattern.compile("(?i).*(\\d{4}-\\d{2}|(?:jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)[a-z]*\\s+\\d{4}|present|current).*(?:-|to|–|—).*");

    private static final String ALL_HEADINGS_PATTERN = "(?:professional\\s+summary|summary|profile|objective|skills?|technical\\s+skills|core\\s+skills|professional\\s+experience|work\\s+experience|experience|employment\\s+history|education|academic\\s+background|certifications?|licenses?|achievements?|accomplishments?|hobbies|interests)";

    public ParsedResumeDto parseToParsedResume(String rawText, String templateId, String targetRole) {
        String text = rawText == null ? "" : rawText.replace("\r", "").trim();
        ParsedResumeDto parsed = new ParsedResumeDto();

        parsed.setTemplateId(hasText(templateId) ? templateId.trim() : "modern");

        List<String> lines = Arrays.stream(text.split("\n"))
                .map(String::trim)
                .filter(line -> !line.isBlank())
                .collect(Collectors.toList());

        parsed.setFullName(extractName(lines));
        parsed.setEmail(extractFirstMatch(EMAIL_PATTERN, text));
        parsed.setPhone(extractFirstMatch(PHONE_PATTERN, text));
        parsed.setLinkedinUrl(normalizeLinkedin(extractFirstMatch(LINKEDIN_PATTERN, text)));

        String summarySection = extractSection(text, "professional\\s+summary|summary|profile|objective");
        parsed.setProfessionalSummary(extractSummary(summarySection, lines, targetRole));

        String skillsSection = extractSection(text, "skills?|technical\\s+skills|core\\s+skills");
        parsed.setSkills(parseSimpleList(skillsSection));

        String experienceSection = extractSection(text, "professional\\s+experience|work\\s+experience|experience|employment\\s+history");
        parsed.setExperiences(parseExperiences(experienceSection));

        String educationSection = extractSection(text, "education|academic\\s+background");
        parsed.setEducations(parseEducations(educationSection));

        String certificationSection = extractSection(text, "certifications?|licenses?");
        parsed.setCertifications(parseCertifications(certificationSection));

        String achievementSection = extractSection(text, "achievements?|accomplishments?");
        parsed.setAchievements(parseSimpleList(achievementSection));

        String hobbySection = extractSection(text, "hobbies|interests");
        parsed.setHobbies(parseSimpleList(hobbySection));

        return parsed;
    }

    private String extractSummary(String summarySection, List<String> lines, String targetRole) {
        String summary = summarySection;
        if (!hasText(summary)) {
            summary = lines.stream()
                    .filter(line -> line.length() >= 40)
                    .filter(line -> !line.contains("@"))
                    .filter(line -> !line.toLowerCase(Locale.ROOT).contains("linkedin"))
                    .findFirst()
                    .orElse("");
        }

        if (!hasText(summary) && hasText(targetRole)) {
            return "Target Role: " + targetRole.trim();
        }

        if (hasText(summary) && hasText(targetRole) && !summary.toLowerCase(Locale.ROOT).contains(targetRole.toLowerCase(Locale.ROOT))) {
            return summary + " Target Role: " + targetRole.trim();
        }

        return summary;
    }

    private String extractName(List<String> lines) {
        for (String line : lines.stream().limit(6).collect(Collectors.toList())) {
            if (line.contains("@")) {
                continue;
            }
            if (line.toLowerCase(Locale.ROOT).contains("linkedin")) {
                continue;
            }
            if (line.length() < 3 || line.length() > 60) {
                continue;
            }
            String compact = line.replaceAll("[^A-Za-z\\s]", "").trim();
            int words = compact.isBlank() ? 0 : compact.split("\\s+").length;
            if (words >= 2 && words <= 5) {
                return line;
            }
        }

        return "Unknown Candidate";
    }

    private String normalizeLinkedin(String linkedin) {
        if (!hasText(linkedin)) {
            return null;
        }
        String value = linkedin.trim();
        if (!value.toLowerCase(Locale.ROOT).startsWith("http")) {
            return "https://" + value;
        }
        return value;
    }

    private String extractFirstMatch(Pattern pattern, String text) {
        if (!hasText(text)) {
            return null;
        }
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return matcher.group().trim();
        }
        return null;
    }

    private String extractSection(String text, String sectionHeadingsPattern) {
        if (!hasText(text)) {
            return "";
        }

        String regex = "(?is)(?:^|\\n)\\s*(?:" + sectionHeadingsPattern + ")\\s*:?\\s*\\n(.*?)(?=\\n\\s*" + ALL_HEADINGS_PATTERN + "\\s*:?\\s*(?:\\n|$)|\\z)";
        Matcher matcher = Pattern.compile(regex).matcher(text);
        return matcher.find() ? matcher.group(1).trim() : "";
    }

    private List<String> parseSimpleList(String section) {
        if (!hasText(section)) {
            return new ArrayList<>();
        }

        return Arrays.stream(section.split("\\n|,|;|\\|"))
                .map(String::trim)
                .map(this::stripListPrefix)
                .filter(this::hasText)
                .distinct()
                .limit(20)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private List<ExperienceDto> parseExperiences(String section) {
        List<ExperienceDto> experiences = new ArrayList<>();
        if (!hasText(section)) {
            return experiences;
        }

        String[] blocks = section.split("\\n\\s*\\n");
        for (String block : blocks) {
            List<String> lines = Arrays.stream(block.split("\\n"))
                    .map(String::trim)
                    .map(this::stripListPrefix)
                    .filter(this::hasText)
                    .collect(Collectors.toList());

            if (lines.isEmpty()) {
                continue;
            }

            ExperienceDto dto = new ExperienceDto();
            int cursor = 0;

            Matcher titleCompanyMatcher = Pattern.compile("(?i)(.+?)\\s+at\\s+(.+)").matcher(lines.get(0));
            if (titleCompanyMatcher.matches()) {
                dto.setJobTitle(titleCompanyMatcher.group(1).trim());
                dto.setCompany(titleCompanyMatcher.group(2).trim());
                cursor = 1;
            } else {
                dto.setJobTitle(lines.get(0));
                cursor = 1;
                if (cursor < lines.size() && !isDateLine(lines.get(cursor))) {
                    dto.setCompany(lines.get(cursor));
                    cursor++;
                }
            }

            if (cursor < lines.size() && isDateLine(lines.get(cursor))) {
                applyDateRange(lines.get(cursor), dto::setStartDate, dto::setEndDate);
                cursor++;
            }

            if (cursor < lines.size()) {
                dto.setDescription(String.join(" ", lines.subList(cursor, lines.size())).trim());
            }

            if (hasText(dto.getJobTitle()) || hasText(dto.getCompany()) || hasText(dto.getDescription())) {
                experiences.add(dto);
            }
        }

        if (experiences.isEmpty() && hasText(section)) {
            ExperienceDto fallback = new ExperienceDto();
            fallback.setDescription(section.replaceAll("\\s+", " ").trim());
            experiences.add(fallback);
        }

        return experiences.stream().limit(5).collect(Collectors.toCollection(ArrayList::new));
    }

    private List<EducationDto> parseEducations(String section) {
        List<EducationDto> educations = new ArrayList<>();
        if (!hasText(section)) {
            return educations;
        }

        String[] blocks = section.split("\\n\\s*\\n");
        for (String block : blocks) {
            List<String> lines = Arrays.stream(block.split("\\n"))
                    .map(String::trim)
                    .map(this::stripListPrefix)
                    .filter(this::hasText)
                    .collect(Collectors.toList());

            if (lines.isEmpty()) {
                continue;
            }

            EducationDto dto = new EducationDto();
            dto.setDegree(lines.get(0));

            int cursor = 1;
            if (cursor < lines.size() && !isDateLine(lines.get(cursor))) {
                dto.setInstitution(lines.get(cursor));
                cursor++;
            }

            if (cursor < lines.size() && isDateLine(lines.get(cursor))) {
                applyDateRange(lines.get(cursor), dto::setStartDate, dto::setEndDate);
                cursor++;
            }

            List<String> remainder = new ArrayList<>();
            while (cursor < lines.size()) {
                String current = lines.get(cursor);
                if (!hasText(dto.getFieldOfStudy()) && current.toLowerCase(Locale.ROOT).startsWith("field")) {
                    dto.setFieldOfStudy(current.replaceFirst("(?i)field\\s*of\\s*study\\s*:?\\s*", "").trim());
                } else {
                    remainder.add(current);
                }
                cursor++;
            }

            if (!remainder.isEmpty()) {
                dto.setDescription(String.join(" ", remainder));
            }

            educations.add(dto);
        }

        return educations.stream().limit(5).collect(Collectors.toCollection(ArrayList::new));
    }

    private List<CertificationDto> parseCertifications(String section) {
        List<CertificationDto> certifications = new ArrayList<>();
        if (!hasText(section)) {
            return certifications;
        }

        List<String> lines = Arrays.stream(section.split("\\n"))
                .map(String::trim)
                .map(this::stripListPrefix)
                .filter(this::hasText)
                .collect(Collectors.toList());

        for (String line : lines) {
            CertificationDto dto = new CertificationDto();
            String[] tokens = line.split("\\s*[|,\\-]\\s*");
            if (tokens.length > 0) {
                dto.setName(tokens[0].trim());
            }
            if (tokens.length > 1) {
                dto.setIssuer(tokens[1].trim());
            }

            Matcher dateMatcher = DATE_TOKEN_PATTERN.matcher(line);
            if (dateMatcher.find()) {
                dto.setIssueDate(dateMatcher.group(1));
            }

            Matcher credentialMatcher = Pattern.compile("(?i)(?:credential\\s*id|id)\\s*[:#\\-]?\\s*([A-Za-z0-9\\-]+)").matcher(line);
            if (credentialMatcher.find()) {
                dto.setCredentialId(credentialMatcher.group(1));
            } else if (tokens.length > 3) {
                dto.setCredentialId(tokens[3].trim());
            }

            if (hasText(dto.getName())) {
                certifications.add(dto);
            }
        }

        return certifications.stream().limit(10).collect(Collectors.toCollection(ArrayList::new));
    }

    private boolean isDateLine(String value) {
        return hasText(value) && DATE_RANGE_LINE_PATTERN.matcher(value).matches();
    }

    private void applyDateRange(String value, java.util.function.Consumer<String> startSetter, java.util.function.Consumer<String> endSetter) {
        String[] parts = value.split("\\s*(?:-|to|–|—)\\s*");
        if (parts.length > 0) {
            startSetter.accept(parts[0].trim());
        }
        if (parts.length > 1) {
            endSetter.accept(parts[1].trim());
        }
    }

    private String stripListPrefix(String line) {
        return line.replaceFirst("^[\\-*\\u2022\\d\\.)\\s]+", "").trim();
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
