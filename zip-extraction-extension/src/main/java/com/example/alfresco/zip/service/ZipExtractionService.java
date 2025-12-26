package com.example.alfresco.zip.service;

import org.alfresco.service.cmr.action.Action;
import org.alfresco.service.cmr.action.ActionService;
import org.alfresco.service.cmr.repository.NodeRef;

public class ZipExtractionService {

    private ActionService actionService;

    /**
     * Extract ZIP content into the destination folder.
     */
    public void extract(String zipNodeRefStr, String destinationFolderStr) {

        NodeRef zipNodeRef = new NodeRef(zipNodeRefStr);
        NodeRef destination = new NodeRef(destinationFolderStr);

        // Create ZIP extract action (used by Share UI)
        Action extract = actionService.createAction("extract-archive");

        // Destination folder parameter
        extract.setParameterValue("destination-folder", destination);

        // Execute synchronously
        actionService.executeAction(extract, zipNodeRef, true, true);
    }

    public void setActionService(ActionService actionService) {
        this.actionService = actionService;
    }
}
