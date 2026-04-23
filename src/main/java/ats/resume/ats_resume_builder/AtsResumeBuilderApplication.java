package ats.resume.ats_resume_builder;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

// Tell Spring to look in your custom packages for Controllers, Models, and Repositories
@SpringBootApplication(scanBasePackages = {"com.ats_resume_builder", "ats.resume.ats_resume_builder"})
@EntityScan(basePackages = "com.ats_resume_builder.model")
@EnableJpaRepositories(basePackages = "com.ats_resume_builder.repository")
public class AtsResumeBuilderApplication {

    public static void main(String[] args) {
        SpringApplication.run(AtsResumeBuilderApplication.class, args);
    }
}