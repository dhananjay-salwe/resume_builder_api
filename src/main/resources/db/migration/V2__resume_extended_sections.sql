ALTER TABLE resume
    ADD COLUMN IF NOT EXISTS template_id VARCHAR(255);

CREATE TABLE IF NOT EXISTS education (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    resume_id BIGINT,
    degree VARCHAR(255),
    institution VARCHAR(255),
    field_of_study VARCHAR(255),
    start_date VARCHAR(20),
    end_date VARCHAR(20),
    description TEXT,
    CONSTRAINT fk_education_resume FOREIGN KEY (resume_id) REFERENCES resume(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS certification (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    resume_id BIGINT,
    name VARCHAR(255),
    issuer VARCHAR(255),
    issue_date VARCHAR(20),
    credential_id VARCHAR(255),
    CONSTRAINT fk_certification_resume FOREIGN KEY (resume_id) REFERENCES resume(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS resume_achievements (
    resume_id BIGINT NOT NULL,
    achievement TEXT,
    CONSTRAINT fk_resume_achievements_resume FOREIGN KEY (resume_id) REFERENCES resume(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS resume_hobbies (
    resume_id BIGINT NOT NULL,
    hobby TEXT,
    CONSTRAINT fk_resume_hobbies_resume FOREIGN KEY (resume_id) REFERENCES resume(id) ON DELETE CASCADE
);
