package com.example.alfresco.zip.action;

import java.util.List;

import org.alfresco.repo.action.executer.ActionExecuterAbstractBase;
import org.alfresco.repo.action.ParameterDefinitionImpl;
import org.alfresco.service.cmr.action.Action;
import org.alfresco.service.cmr.action.ParameterDefinition;
import org.alfresco.service.cmr.dictionary.DataTypeDefinition;
import org.alfresco.service.cmr.repository.NodeRef;

import com.example.alfresco.zip.service.ZipExtractionService;

public class ZipExtractAction extends ActionExecuterAbstractBase {

    public static final String NAME = "zip-extract";
    public static final String PARAM_DESTINATION = "destination";

    private ZipExtractionService zipExtractionService;

    @Override
    protected void executeImpl(Action action, NodeRef zipNodeRef) {

        NodeRef destination =
                (NodeRef) action.getParameterValue(PARAM_DESTINATION);

        if (destination == null) {
            throw new IllegalArgumentException("Destination folder is required");
        }

        zipExtractionService.extract(zipNodeRef, destination);
    }

    /**
     * REQUIRED by Alfresco (ParameterizedItemAbstractBase)
     */
    @Override
    protected void addParameterDefinitions(List<ParameterDefinition> paramList) {

        paramList.add(
            new ParameterDefinitionImpl(
                PARAM_DESTINATION,
                DataTypeDefinition.NODE_REF,
                true, // mandatory
                getParamDisplayLabel(PARAM_DESTINATION)
            )
        );
    }

    public void setZipExtractionService(ZipExtractionService service) {
        this.zipExtractionService = service;
    }
}
