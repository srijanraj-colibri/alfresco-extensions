package com.example.alfresco.autotagsuggestions.service;

import com.example.alfresco.autotagsuggestions.dao.AutoTagSuggestionsDao;

import java.util.List;
import java.util.Map;

public class AutoTagSuggestionsService {

    private AutoTagSuggestionsDao dao;

    public void setDao(AutoTagSuggestionsDao dao) {
        this.dao = dao;
    }

    public void receiveSuggestions(
            String nodeRef,
            List<Map<String, Object>> tags,
            String source) {

        for (Map<String, Object> t : tags) {
            String tag = (String) t.get("tag");
            double confidence =
                ((Number) t.get("confidence")).doubleValue();

            dao.saveSuggestion(nodeRef, tag, confidence, source);
        }
    }

    public List<Map<String, Object>> getPendingSuggestions() {
        return dao.findPending();
    }
}
