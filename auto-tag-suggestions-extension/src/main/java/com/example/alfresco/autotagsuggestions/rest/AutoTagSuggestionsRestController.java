package com.example.alfresco.autotagsuggestions.rest;

import com.example.alfresco.autotagsuggestions.service.AutoTagSuggestionsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.extensions.webscripts.annotation.*;

import java.util.List;
import java.util.Map;

@WebApi(
    description = "Auto Tag Suggestions API",
    scope = Api.SCOPE.PUBLIC
)
@RequestMapping("/autotag-suggestions/versions/1")
public class AutoTagSuggestionsRestController {

    @Autowired
    private AutoTagSuggestionsService service;

    @PostMapping("/suggestions")
    public void receiveSuggestions(
            @RequestBody Map<String, Object> payload) {

        String nodeRef = (String) payload.get("nodeRef");
        String source = (String) payload.get("source");

        List<Map<String, Object>> tags =
            (List<Map<String, Object>>) payload.get("tags");

        service.receiveSuggestions(nodeRef, tags, source);
    }

    @GetMapping("/pending")
    public List<Map<String, Object>> getPendingSuggestions() {
        return service.getPendingSuggestions();
    }
}
