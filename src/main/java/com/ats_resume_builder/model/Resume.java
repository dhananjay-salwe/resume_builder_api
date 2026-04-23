package com.ats_resume_builder.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;

import java.util.ArrayList;
import java.util.List;

@Entity
public class Resume {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String fullName;
    private String email;
    private String phone;

	private String linkedinUrl;

	private String templateId;
    
    @Column(columnDefinition = "TEXT")
    private String professionalSummary;

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JoinColumn(name = "resume_id")
	private List<Experience> experiences = new ArrayList<>();

	@OneToMany(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
	@JoinColumn(name = "resume_id")
	private List<Education> educations = new ArrayList<>();

	@OneToMany(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
	@JoinColumn(name = "resume_id")
	private List<Certification> certifications = new ArrayList<>();

    @ElementCollection
	@CollectionTable(name = "resume_skills", joinColumns = @JoinColumn(name = "resume_id"))
	@Column(name = "skill")
	private List<String> skills = new ArrayList<>();

	@ElementCollection
	@CollectionTable(name = "resume_achievements", joinColumns = @JoinColumn(name = "resume_id"))
	@Column(name = "achievement", columnDefinition = "TEXT")
	private List<String> achievements = new ArrayList<>();

	@ElementCollection
	@CollectionTable(name = "resume_hobbies", joinColumns = @JoinColumn(name = "resume_id"))
	@Column(name = "hobby", columnDefinition = "TEXT")
	private List<String> hobbies = new ArrayList<>();

    private int lastAtsScore;

	@ElementCollection
	@CollectionTable(name = "resume_improvement_suggestions", joinColumns = @JoinColumn(name = "resume_id"))
	@Column(name = "suggestion", columnDefinition = "TEXT")
	private List<String> improvementSuggestions = new ArrayList<>();

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public String getLinkedinUrl() {
		return linkedinUrl;
	}

	public void setLinkedinUrl(String linkedinUrl) {
		this.linkedinUrl = linkedinUrl;
	}

	public String getTemplateId() {
		return templateId;
	}

	public void setTemplateId(String templateId) {
		this.templateId = templateId;
	}

	public String getProfessionalSummary() {
		return professionalSummary;
	}

	public void setProfessionalSummary(String professionalSummary) {
		this.professionalSummary = professionalSummary;
	}

	public List<Experience> getExperiences() {
		return experiences;
	}

	public void setExperiences(List<Experience> experiences) {
		this.experiences = experiences;
	}

	public List<String> getSkills() {
		return skills;
	}

	public void setSkills(List<String> skills) {
		this.skills = skills;
	}

	public List<String> getAchievements() {
		return achievements;
	}

	public void setAchievements(List<String> achievements) {
		this.achievements = achievements;
	}

	public List<String> getHobbies() {
		return hobbies;
	}

	public void setHobbies(List<String> hobbies) {
		this.hobbies = hobbies;
	}

	public List<Education> getEducations() {
		return educations;
	}

	public void setEducations(List<Education> educations) {
		this.educations = educations;
	}

	public List<Certification> getCertifications() {
		return certifications;
	}

	public void setCertifications(List<Certification> certifications) {
		this.certifications = certifications;
	}

	public int getLastAtsScore() {
		return lastAtsScore;
	}

	public void setLastAtsScore(int lastAtsScore) {
		this.lastAtsScore = lastAtsScore;
	}

	public List<String> getImprovementSuggestions() {
		return improvementSuggestions;
	}

	public void setImprovementSuggestions(List<String> improvementSuggestions) {
		this.improvementSuggestions = improvementSuggestions;
	}
}