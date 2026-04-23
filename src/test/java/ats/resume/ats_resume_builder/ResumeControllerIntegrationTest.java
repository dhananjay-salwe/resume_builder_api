package ats.resume.ats_resume_builder;

import com.ats_resume_builder.model.Resume;
import com.ats_resume_builder.repository.ResumeRepository;
import com.ats_resume_builder.service.DocumentTextExtractionService;
import com.ats_resume_builder.service.OptimizationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ResumeControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ResumeRepository resumeRepository;

    @MockBean
    private OptimizationService optimizationService;

    @MockBean
    private DocumentTextExtractionService documentTextExtractionService;

    @BeforeEach
    void setUp() {
        resumeRepository.deleteAll();
        when(optimizationService.getResumeImprovementFeedback(any(Resume.class)))
                .thenReturn(List.of(
                        "Add measurable metrics to recent experience bullets.",
                        "Include target-role keywords like AWS and Spring Security.",
                        "Expand professional summary with impact and specialization."
                ));
    }

    @Test
    void createResume_withExtendedPayload_returnsTemplateAndSuggestions() throws Exception {
        String payload = """
                {
                  "templateId": "executive",
                  "fullName": "Jane Doe",
                  "email": "jane@example.com",
                  "phone": "9999999999",
                  "linkedinUrl": "https://linkedin.com/in/jane-doe",
                  "professionalSummary": "Java backend engineer focused on ATS-ready resume pipelines.",
                  "skills": ["Java", "Spring Boot"],
                  "experiences": [
                    {
                      "jobTitle": "Backend Developer",
                      "company": "Acme",
                      "startDate": "2023-01",
                      "endDate": "2024-01",
                      "description": "Built APIs"
                    }
                  ],
                  "educations": [
                    {
                      "degree": "B.Tech",
                      "institution": "ABC University",
                      "fieldOfStudy": "Computer Science",
                      "startDate": "2018-07",
                      "endDate": "2022-06",
                      "description": "Graduated with distinction"
                    }
                  ],
                  "certifications": [
                    {
                      "name": "AWS CCP",
                      "issuer": "Amazon",
                      "issueDate": "2024-03",
                      "credentialId": "ABC-123"
                    }
                  ],
                  "achievements": ["Won hackathon"],
                  "hobbies": ["Chess"]
                }
                """;

        mockMvc.perform(post("/api/resumes/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.templateId").value("executive"))
                .andExpect(jsonPath("$.lastAtsScore").isNumber())
                .andExpect(jsonPath("$.improvementSuggestions").isArray());
    }

    @Test
    void transformExistingResume_returnsParsedResumeContract() throws Exception {
        String extractedText = """
                John Smith
                john.smith@example.com
                +91 9876543210
                https://linkedin.com/in/johnsmith

                PROFESSIONAL SUMMARY
                Backend engineer with experience in Java and Spring Boot.

                SKILLS
                Java, Spring Boot, MySQL, AWS

                EXPERIENCE
                Backend Engineer at Acme
                2023-01 - 2025-01
                Built APIs and improved ATS score quality.

                EDUCATION
                B.Tech Computer Science
                XYZ University
                2018-07 - 2022-06

                CERTIFICATIONS
                AWS Certified Cloud Practitioner | Amazon | 2024-01 | Credential ID: AWS-123

                ACHIEVEMENTS
                Improved API response time by 40%

                HOBBIES
                Reading
                """;

        when(documentTextExtractionService.extractText(any())).thenReturn(extractedText);

        MockMultipartFile file = new MockMultipartFile(
                "resumeFile",
                "resume.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "dummy file content".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/resumes/transform-existing")
                        .file(file)
                        .param("templateId", "classic")
                        .param("targetRole", "Senior Backend Engineer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.lastAtsScore").isNumber())
                .andExpect(jsonPath("$.improvementSuggestions").isArray())
                .andExpect(jsonPath("$.parsedResume.templateId").value("classic"))
                .andExpect(jsonPath("$.parsedResume.email").value("john.smith@example.com"));
    }

    @Test
    void downloadResume_returnsPdfBytes() throws Exception {
        Resume resume = new Resume();
        resume.setTemplateId("modern");
        resume.setFullName("Download Test");
        resume.setEmail("download@example.com");
        resume.setPhone("9876543210");
        resume.setLinkedinUrl("https://linkedin.com/in/download-test");
        resume.setProfessionalSummary("Summary");
        resume.setSkills(new ArrayList<>(List.of("Java", "Spring Boot")));
        resume.setAchievements(new ArrayList<>());
        resume.setHobbies(new ArrayList<>());
        resume.setExperiences(new ArrayList<>());
        resume.setEducations(new ArrayList<>());
        resume.setCertifications(new ArrayList<>());
        resume.setImprovementSuggestions(new ArrayList<>());

        Resume saved = resumeRepository.save(resume);

        MvcResult result = mockMvc.perform(get("/api/resumes/{id}/download", saved.getId()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")))
                .andReturn();

        byte[] bytes = result.getResponse().getContentAsByteArray();
        assertTrue(bytes.length > 10);
        assertEquals("%PDF", new String(bytes, 0, 4, StandardCharsets.US_ASCII));
    }
}
