package com.example.alfresco.zip.api;

import java.util.Map;

import org.alfresco.web.scripts.Cache;
import org.alfresco.web.scripts.DeclarativeWebScript;
import org.alfresco.web.scripts.Status;
import org.alfresco.web.scripts.WebScriptRequest;

import com.example.alfresco.zip.service.ZipExtractionService;

public class ZipExtractPost extends DeclarativeWebScript {

    private ZipExtractionService zipExtractionService;

    @Override
    protected Map<String, Object> executeImpl(
            WebScriptRequest req,
            Status status,
            Cache cache) {

        String zipNodeRef =
                (String) req.getJsonContent().get("zipNodeRef");

        String destinationFolder =
                (String) req.getJsonContent().get("destinationFolder");

        zipExtractionService.extract(zipNodeRef, destinationFolder);

        return Map.of(
                "status", "OK",
                "message", "ZIP extraction triggered"
        );
    }

    public void setZipExtractionService(
            ZipExtractionService zipExtractionService) {
        this.zipExtractionService = zipExtractionService;
    }
}
