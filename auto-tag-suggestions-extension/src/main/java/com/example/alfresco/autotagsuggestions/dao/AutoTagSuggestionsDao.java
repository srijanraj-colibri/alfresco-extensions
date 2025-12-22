package com.example.alfresco.autotagsuggestions.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DuplicateKeyException;

import java.util.List;
import java.util.Map;

public class AutoTagSuggestionsDao {

    private JdbcTemplate jdbcTemplate;

    public void setJdbcTemplate(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void saveSuggestion(
            String nodeRef,
            String tag,
            double confidence,
            String source) {

        try {
            jdbcTemplate.update(
                """
                INSERT INTO alf_auto_tag_suggestions
                (node_ref, tag, confidence, source)
                VALUES (?, ?, ?, ?)
                """,
                nodeRef, tag, confidence, source
            );
        } catch (DuplicateKeyException e) {
            jdbcTemplate.update(
                """
                UPDATE alf_auto_tag_suggestions
                SET confidence = ?, source = ?
                WHERE node_ref = ? AND tag = ?
                """,
                confidence, source, nodeRef, tag
            );
        }
    }

    public List<Map<String, Object>> findPending() {
        return jdbcTemplate.queryForList(
            "SELECT * FROM alf_auto_tag_suggestions WHERE status = 'PENDING'"
        );
    }
}
