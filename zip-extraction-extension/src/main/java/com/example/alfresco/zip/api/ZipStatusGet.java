package com.example.alfresco.zip.api;

import java.io.IOException;

import org.springframework.extensions.webscripts.AbstractWebScript;
import org.springframework.extensions.webscripts.WebScriptRequest;
import org.springframework.extensions.webscripts.WebScriptResponse;

import com.example.alfresco.zip.service.ZipExtractionService;

public class ZipStatusGet extends AbstractWebScript {

    private ZipExtractionService zipExtractionService;

    @Override
    public void execute(WebScriptRequest req, WebScriptResponse res)
            throws IOException {

        String id = req.getServiceMatch().getTemplateVars().get("id");
        String status = zipExtractionService.getStatus(id);

        res.setContentType("application/json");
        res.getWriter().write("{\"status\":\"" + status + "\"}");
    }

    public void setZipExtractionService(
            ZipExtractionService zipExtractionService) {
        this.zipExtractionService = zipExtractionService;
    }
}
