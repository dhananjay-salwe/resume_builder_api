package com.ats_resume_builder.Controller;

import com.ats_resume_builder.dto.ResumeCreateRequest;
import com.ats_resume_builder.dto.ResumeResponse;
import com.ats_resume_builder.dto.ResumeTransformResponse;
import com.ats_resume_builder.service.OptimizationService;
import com.ats_resume_builder.service.ResumeManagementService;

import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.ats_resume_builder.model.Resume;
import com.ats_resume_builder.service.PdfGenerationService;


@RestController
@RequestMapping("/api/resumes")
@CrossOrigin(origins = "http://localhost:5173") // Allow CORS for all origins (for development purposes)
public class ResumeController {

    private final ResumeManagementService resumeManagementService;
    private final OptimizationService optimizationService;
    private final PdfGenerationService pdfGenerationService;

    public ResumeController(
            ResumeManagementService resumeManagementService,
            OptimizationService optimizationService,
            PdfGenerationService pdfGenerationService
    ) {
        this.resumeManagementService = resumeManagementService;
        this.optimizationService = optimizationService;
        this.pdfGenerationService = pdfGenerationService;
    }

    @PostMapping("/create")
    public ResponseEntity<ResumeResponse> createResume(@Valid @RequestBody ResumeCreateRequest request) {
        return ResponseEntity.ok(resumeManagementService.createResume(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResumeResponse> getResume(@PathVariable Long id) {
        return resumeManagementService.getResume(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping(value = "/transform-existing", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResumeTransformResponse> transformExistingResume(
            @RequestPart("resumeFile") MultipartFile resumeFile,
            @RequestParam(value = "templateId", required = false) String templateId,
            @RequestParam(value = "targetRole", required = false) String targetRole
    ) {
        return ResponseEntity.ok(resumeManagementService.transformExisting(resumeFile, templateId, targetRole));
    }

    @PostMapping("/optimize-bullet")
    public ResponseEntity<String> optimizeBullet(@RequestBody String rawBulletPoint) {
        if (rawBulletPoint == null || rawBulletPoint.trim().isEmpty()) {
            throw new IllegalArgumentException("Bullet text cannot be empty");
        }
        String optimizedText = optimizationService.optimizeBulletPoint(rawBulletPoint);
        return ResponseEntity.ok(optimizedText);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadResumePdf(@PathVariable Long id) {
        Resume resume = resumeManagementService.getResumeEntity(id).orElse(null);
        if (resume == null) return ResponseEntity.notFound().build();

        byte[] pdfBytes = pdfGenerationService.generateAtsPdf(resume);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        String filename = resume.getFullName() != null ? resume.getFullName().replaceAll("\\s+", "_") + "_Resume.pdf" : "resume.pdf";
        headers.setContentDisposition(ContentDisposition.attachment().filename(filename).build());

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdfBytes);
    }

}