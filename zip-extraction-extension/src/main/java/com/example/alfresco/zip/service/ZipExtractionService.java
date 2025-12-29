package com.example.alfresco.zip.service;

import org.alfresco.model.ContentModel;
import org.alfresco.service.cmr.repository.*;
import org.alfresco.service.namespace.QName;

import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class ZipExtractionService {

    private NodeService nodeService;
    private ContentService contentService;

    public void extract(NodeRef zipNode, NodeRef destination) {

        ContentReader reader =
                contentService.getReader(zipNode, ContentModel.PROP_CONTENT);

        if (reader == null) {
            throw new IllegalStateException("ZIP node has no content");
        }

        try (InputStream is = reader.getContentInputStream();
             ZipInputStream zis = new ZipInputStream(is)) {

            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {

                if (entry.isDirectory()) {
                    continue;
                }

                String name = entry.getName();
                if (name.contains("/")) {
                    name = name.substring(name.lastIndexOf("/") + 1);
                }

                NodeRef file =
                        nodeService.createNode(
                                destination,
                                ContentModel.ASSOC_CONTAINS,
                                QName.createQName(
                                        ContentModel.PROP_NAME.getNamespaceURI(), name),
                                ContentModel.TYPE_CONTENT
                        ).getChildRef();

                ContentWriter writer =
                        contentService.getWriter(file, ContentModel.PROP_CONTENT, true);

                writer.putContent(zis);
            }

        } catch (Exception e) {
            throw new RuntimeException("ZIP extraction failed", e);
        }
    }

    public void setNodeService(NodeService nodeService) {
        this.nodeService = nodeService;
    }

    public void setContentService(ContentService contentService) {
        this.contentService = contentService;
    }
}
