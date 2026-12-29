CREATE TABLE repo_evidence (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    repo_name VARCHAR(120) NOT NULL UNIQUE,
    description TEXT,
    primary_language VARCHAR(60),
    topics_json TEXT,
    dependencies_json TEXT,
    readme_excerpt TEXT,
    repo_url VARCHAR(255) NOT NULL,
    synced_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE job_analyses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    company_name VARCHAR(150) NOT NULL,
    role_title VARCHAR(150) NOT NULL,
    jd_text MEDIUMTEXT NOT NULL,
    fit_score INT,
    matched_skills_json TEXT,
    missing_skills_json TEXT,
    evidence_citations_json TEXT,
    cover_letter_draft MEDIUMTEXT,
    interview_questions_json TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
