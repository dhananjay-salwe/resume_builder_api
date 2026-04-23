package com.ats_resume_builder.service;

import com.ats_resume_builder.dto.CertificationDto;
import com.ats_resume_builder.dto.EducationDto;
import com.ats_resume_builder.dto.ExperienceDto;
import com.ats_resume_builder.dto.ParsedResumeDto;
import com.ats_resume_builder.dto.ResumeCreateRequest;
import com.ats_resume_builder.dto.ResumeResponse;
import com.ats_resume_builder.dto.ResumeTransformResponse;
import com.ats_resume_builder.model.Certification;
import com.ats_resume_builder.model.Education;
import com.ats_resume_builder.model.Experience;
import com.ats_resume_builder.model.Resume;
import com.ats_resume_builder.repository.ResumeRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ResumeManagementService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "doc", "docx");

    private final ResumeRepository resumeRepository;
    private final AtsScoringService atsScoringService;
    private final DocumentTextExtractionService documentTextExtractionService;
    private final ResumeParsingService resumeParsingService;

    public ResumeManagementService(
            ResumeRepository resumeRepository,
            AtsScoringService atsScoringService,
            DocumentTextExtractionService documentTextExtractionService,
            ResumeParsingService resumeParsingService
    ) {
        this.resumeRepository = resumeRepository;
        this.atsScoringService = atsScoringService;
        this.documentTextExtractionService = documentTextExtractionService;
        this.resumeParsingService = resumeParsingService;
    }

    public ResumeResponse createResume(ResumeCreateRequest request) {
        Resume resume = toResumeEntity(request);
        int score = atsScoringService.calculateScore(resume);
        resume.setLastAtsScore(score);
        Resume saved = resumeRepository.save(resume);
        return toResumeResponse(saved);
    }

    public ResumeTransformResponse transformExisting(MultipartFile resumeFile, String templateId, String targetRole) {
        validateFile(resumeFile);

        String text = documentTextExtractionService.extractText(resumeFile);
        ParsedResumeDto parsedResume = resumeParsingService.parseToParsedResume(text, normalizeTemplateId(templateId), targetRole);

        Resume resume = toResumeEntity(parsedResume);
        int score = atsScoringService.calculateScore(resume);
        resume.setLastAtsScore(score);

        Resume saved = resumeRepository.save(resume);

        ResumeTransformResponse response = new ResumeTransformResponse();
        response.setId(saved.getId());
        response.setLastAtsScore(saved.getLastAtsScore());
        response.setImprovementSuggestions(new ArrayList<>(saved.getImprovementSuggestions()));
        response.setParsedResume(toParsedResumeDto(saved));

        return response;
    }

    public Optional<ResumeResponse> getResume(Long id) {
        return resumeRepository.findById(id).map(this::toResumeResponse);
    }

    public Optional<Resume> getResumeEntity(Long id) {
        return resumeRepository.findById(id);
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("resumeFile is required and cannot be empty");
        }

        String filename = file.getOriginalFilename();
        if (filename == null || !filename.contains(".")) {
            throw new IllegalArgumentException("resumeFile must be a .pdf, .doc, or .docx file");
        }

        String extension = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Unsupported file type. Allowed types: pdf, doc, docx");
        }
    }

    private Resume toResumeEntity(ResumeCreateRequest request) {
        Resume resume = new Resume();

        resume.setTemplateId(normalizeTemplateId(request.getTemplateId()));
        resume.setFullName(trimOrNull(request.getFullName()));
        resume.setEmail(trimOrNull(request.getEmail()));
        resume.setPhone(trimOrNull(request.getPhone()));
        resume.setLinkedinUrl(trimOrNull(request.getLinkedinUrl()));
        resume.setProfessionalSummary(trimOrNull(request.getProfessionalSummary()));

        resume.setSkills(sanitizeStringList(request.getSkills()));
        resume.setAchievements(sanitizeStringList(request.getAchievements()));
        resume.setHobbies(sanitizeStringList(request.getHobbies()));

        resume.setExperiences(mapExperienceDtos(request.getExperiences()));
        resume.setEducations(mapEducationDtos(request.getEducations()));
        resume.setCertifications(mapCertificationDtos(request.getCertifications()));

        return resume;
    }

    private Resume toResumeEntity(ParsedResumeDto parsedResume) {
        ResumeCreateRequest request = new ResumeCreateRequest();
        request.setTemplateId(parsedResume.getTemplateId());
        request.setFullName(defaultIfBlank(parsedResume.getFullName(), "Unknown Candidate"));
        request.setEmail(defaultIfBlank(parsedResume.getEmail(), "unknown@example.com"));
        request.setPhone(defaultIfBlank(parsedResume.getPhone(), "0000000000"));
        request.setLinkedinUrl(parsedResume.getLinkedinUrl());
        request.setProfessionalSummary(parsedResume.getProfessionalSummary());
        request.setSkills(parsedResume.getSkills());
        request.setExperiences(parsedResume.getExperiences());
        request.setEducations(parsedResume.getEducations());
        request.setCertifications(parsedResume.getCertifications());
        request.setAchievements(parsedResume.getAchievements());
        request.setHobbies(parsedResume.getHobbies());

        return toResumeEntity(request);
    }

    private ResumeResponse toResumeResponse(Resume resume) {
        ResumeResponse response = new ResumeResponse();
        response.setId(resume.getId());
        response.setTemplateId(normalizeTemplateId(resume.getTemplateId()));
        response.setFullName(resume.getFullName());
        response.setEmail(resume.getEmail());
        response.setPhone(resume.getPhone());
        response.setLinkedinUrl(resume.getLinkedinUrl());
        response.setProfessionalSummary(resume.getProfessionalSummary());

        response.setSkills(new ArrayList<>(nullSafeList(resume.getSkills())));
        response.setAchievements(new ArrayList<>(nullSafeList(resume.getAchievements())));
        response.setHobbies(new ArrayList<>(nullSafeList(resume.getHobbies())));
        response.setExperiences(mapExperienceEntities(resume.getExperiences()));
        response.setEducations(mapEducationEntities(resume.getEducations()));
        response.setCertifications(mapCertificationEntities(resume.getCertifications()));

        response.setLastAtsScore(resume.getLastAtsScore());
        response.setImprovementSuggestions(new ArrayList<>(nullSafeList(resume.getImprovementSuggestions())));

        return response;
    }

    private ParsedResumeDto toParsedResumeDto(Resume resume) {
        ParsedResumeDto parsed = new ParsedResumeDto();
        parsed.setTemplateId(normalizeTemplateId(resume.getTemplateId()));
        parsed.setFullName(resume.getFullName());
        parsed.setEmail(resume.getEmail());
        parsed.setPhone(resume.getPhone());
        parsed.setLinkedinUrl(resume.getLinkedinUrl());
        parsed.setProfessionalSummary(resume.getProfessionalSummary());

        parsed.setSkills(new ArrayList<>(nullSafeList(resume.getSkills())));
        parsed.setAchievements(new ArrayList<>(nullSafeList(resume.getAchievements())));
        parsed.setHobbies(new ArrayList<>(nullSafeList(resume.getHobbies())));
        parsed.setExperiences(mapExperienceEntities(resume.getExperiences()));
        parsed.setEducations(mapEducationEntities(resume.getEducations()));
        parsed.setCertifications(mapCertificationEntities(resume.getCertifications()));

        return parsed;
    }

    private List<Experience> mapExperienceDtos(List<ExperienceDto> dtos) {
        return nullSafeList(dtos).stream().map(dto -> {
            Experience experience = new Experience();
            experience.setJobTitle(trimOrNull(dto.getJobTitle()));
            experience.setCompany(trimOrNull(dto.getCompany()));
            experience.setStartDate(trimOrNull(dto.getStartDate()));
            experience.setEndDate(trimOrNull(dto.getEndDate()));
            experience.setDescription(trimOrNull(dto.getDescription()));
            return experience;
        }).collect(Collectors.toCollection(ArrayList::new));
    }

    private List<Education> mapEducationDtos(List<EducationDto> dtos) {
        return nullSafeList(dtos).stream().map(dto -> {
            Education education = new Education();
            education.setDegree(trimOrNull(dto.getDegree()));
            education.setInstitution(trimOrNull(dto.getInstitution()));
            education.setFieldOfStudy(trimOrNull(dto.getFieldOfStudy()));
            education.setStartDate(trimOrNull(dto.getStartDate()));
            education.setEndDate(trimOrNull(dto.getEndDate()));
            education.setDescription(trimOrNull(dto.getDescription()));
            return education;
        }).collect(Collectors.toCollection(ArrayList::new));
    }

    private List<Certification> mapCertificationDtos(List<CertificationDto> dtos) {
        return nullSafeList(dtos).stream().map(dto -> {
            Certification certification = new Certification();
            certification.setName(trimOrNull(dto.getName()));
            certification.setIssuer(trimOrNull(dto.getIssuer()));
            certification.setIssueDate(trimOrNull(dto.getIssueDate()));
            certification.setCredentialId(trimOrNull(dto.getCredentialId()));
            return certification;
        }).collect(Collectors.toCollection(ArrayList::new));
    }

    private List<ExperienceDto> mapExperienceEntities(List<Experience> entities) {
        return nullSafeList(entities).stream().map(entity -> {
            ExperienceDto dto = new ExperienceDto();
            dto.setJobTitle(entity.getJobTitle());
            dto.setCompany(entity.getCompany());
            dto.setStartDate(entity.getStartDate());
            dto.setEndDate(entity.getEndDate());
            dto.setDescription(entity.getDescription());
            return dto;
        }).collect(Collectors.toCollection(ArrayList::new));
    }

    private List<EducationDto> mapEducationEntities(List<Education> entities) {
        return nullSafeList(entities).stream().map(entity -> {
            EducationDto dto = new EducationDto();
            dto.setDegree(entity.getDegree());
            dto.setInstitution(entity.getInstitution());
            dto.setFieldOfStudy(entity.getFieldOfStudy());
            dto.setStartDate(entity.getStartDate());
            dto.setEndDate(entity.getEndDate());
            dto.setDescription(entity.getDescription());
            return dto;
        }).collect(Collectors.toCollection(ArrayList::new));
    }

    private List<CertificationDto> mapCertificationEntities(List<Certification> entities) {
        return nullSafeList(entities).stream().map(entity -> {
            CertificationDto dto = new CertificationDto();
            dto.setName(entity.getName());
            dto.setIssuer(entity.getIssuer());
            dto.setIssueDate(entity.getIssueDate());
            dto.setCredentialId(entity.getCredentialId());
            return dto;
        }).collect(Collectors.toCollection(ArrayList::new));
    }

    private List<String> sanitizeStringList(List<String> input) {
        return nullSafeList(input).stream()
                .map(this::trimOrNull)
                .filter(this::hasText)
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private String normalizeTemplateId(String templateId) {
        if (!hasText(templateId)) {
            return "modern";
        }

        String value = templateId.trim().toLowerCase(Locale.ROOT);
        if (value.equals("modern") || value.equals("classic") || value.equals("executive")) {
            return value;
        }
        return "modern";
    }

    private String defaultIfBlank(String value, String fallback) {
        return hasText(value) ? value.trim() : fallback;
    }

    private String trimOrNull(String value) {
        return hasText(value) ? value.trim() : null;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private <T> List<T> nullSafeList(List<T> values) {
        return values == null ? new ArrayList<>() : values;
    }
}
