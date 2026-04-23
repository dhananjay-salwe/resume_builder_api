package com.ats_resume_builder.dto;

import java.util.ArrayList;
import java.util.List;

public class ResumeTransformResponse {

    private Long id;
    private int lastAtsScore;
    private List<String> improvementSuggestions = new ArrayList<>();
    private ParsedResumeDto parsedResume;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public ParsedResumeDto getParsedResume() {
        return parsedResume;
    }

    public void setParsedResume(ParsedResumeDto parsedResume) {
        this.parsedResume = parsedResume;
    }
}
