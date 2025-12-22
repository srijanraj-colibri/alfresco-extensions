package com.example.alfresco.autotagsuggestions.bootstrap;

import org.springframework.jdbc.core.JdbcTemplate;
import javax.sql.DataSource;

public class AutoTagSuggestionsTableBootstrap {

    private JdbcTemplate jdbcTemplate;

    public void setDataSource(DataSource dataSource) {
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    public void init() {
        jdbcTemplate.execute("""
            CREATE TABLE IF NOT EXISTS alf_auto_tag_suggestions (
                id BIGSERIAL PRIMARY KEY,
                node_ref VARCHAR(64) NOT NULL,
                tag VARCHAR(255) NOT NULL,
                confidence DECIMAL(5,4) NOT NULL,
                status VARCHAR(40) NOT NULL DEFAULT 'PENDING',
                source VARCHAR(50),
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
        """);

        jdbcTemplate.execute("""
            CREATE UNIQUE INDEX IF NOT EXISTS uq_auto_tag_node_tag
            ON alf_auto_tag_suggestions (node_ref, tag)
        """);

        jdbcTemplate.execute("""
            CREATE INDEX IF NOT EXISTS idx_auto_tag_status
            ON alf_auto_tag_suggestions (status)
        """);

        jdbcTemplate.execute("""
            CREATE INDEX IF NOT EXISTS idx_auto_tag_node
            ON alf_auto_tag_suggestions (node_ref)
        """);
    }
}
