package com.example.alfresco.zip.api;

import org.alfresco.service.cmr.action.*;
import org.alfresco.service.cmr.repository.NodeRef;
import org.springframework.extensions.webscripts.*;

import java.util.HashMap;
import java.util.Map;

public class ZipExtractPost extends DeclarativeWebScript {

    private ActionService actionService;

    @Override
    protected Map<String, Object> executeImpl(
            WebScriptRequest req, Status status, Cache cache) {

        Map<String, Object> json =
                (Map<String, Object>) req.parseContent();

        String zipNodeId = (String) json.get("zipNodeId");
        String destinationFolderId =
                (String) json.get("destinationFolderId");

        NodeRef zipNode =
                new NodeRef("workspace://SpacesStore/" + zipNodeId);
        NodeRef destination =
                new NodeRef("workspace://SpacesStore/" + destinationFolderId);

        Action action = actionService.createAction("zip-extract");
        action.setParameterValue("destination", destination);

        // async=true → safe for large ZIPs
        actionService.executeAction(action, zipNode, false, true);

        Map<String, Object> model = new HashMap<>();
        model.put("result", "ZIP extraction started");
        return model;
    }

    public void setActionService(ActionService actionService) {
        this.actionService = actionService;
    }
}
