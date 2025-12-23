package com.example.alfresco.events;

import org.alfresco.model.ContentModel;
import org.alfresco.repo.node.NodeServicePolicies;
import org.alfresco.repo.policy.Behaviour;
import org.alfresco.repo.policy.JavaBehaviour;
import org.alfresco.repo.policy.PolicyComponent;
import org.alfresco.repo.security.authentication.AuthenticationUtil;
import org.alfresco.repo.transaction.AlfrescoTransactionSupport;
import org.alfresco.service.cmr.model.FileFolderService;
import org.alfresco.service.cmr.model.FileInfo;
import org.alfresco.service.cmr.repository.*;
import org.alfresco.service.namespace.QName;
import org.alfresco.util.PropertyCheck;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;

import java.io.Serializable;
import java.util.*;

public class UploadEventBehaviour
        implements NodeServicePolicies.OnUpdatePropertiesPolicy,
                   NodeServicePolicies.BeforeDeleteNodePolicy {

    private static final Log LOGGER =
            LogFactory.getLog(UploadEventBehaviour.class);

    /* ============================================================
       =============== CONSTANTS (COMMUNITY SAFE) =================
       ============================================================ */

    private static final String TX_PROCESSED_BINARY =
            "TX_PROCESSED_BINARY";

    /** Rendition aspect QName (NO RenditionModel dependency) */
    private static final QName ASPECT_RENDITION =
            QName.createQName(
                    "http://www.alfresco.org/model/rendition/1.0",
                    "rendition"
            );

    /* ---------- Audit-only properties ---------- */
    private static final Set<QName> AUDIT_PROPS = Set.of(
            ContentModel.PROP_MODIFIED,
            ContentModel.PROP_MODIFIER,
            ContentModel.PROP_ACCESSED,
            ContentModel.PROP_CREATED,
            ContentModel.PROP_CREATOR
    );

    private PolicyComponent policyComponent;
    private NodeService nodeService;
    private FileFolderService fileFolderService;
    private ActiveMQPublisher publisher;

    /* ============================================================
       =================== Spring setters =========================
       ============================================================ */

    public void setPolicyComponent(PolicyComponent policyComponent) {
        this.policyComponent = policyComponent;
    }

    public void setNodeService(NodeService nodeService) {
        this.nodeService = nodeService;
    }

    public void setFileFolderService(FileFolderService fileFolderService) {
        this.fileFolderService = fileFolderService;
    }

    public void setPublisher(ActiveMQPublisher publisher) {
        this.publisher = publisher;
    }

    /* ============================================================
       ======================= Init ===============================
       ============================================================ */

    public void init() {

        PropertyCheck.mandatory(this, "policyComponent", policyComponent);
        PropertyCheck.mandatory(this, "nodeService", nodeService);
        PropertyCheck.mandatory(this, "fileFolderService", fileFolderService);
        PropertyCheck.mandatory(this, "publisher", publisher);

        policyComponent.bindClassBehaviour(
                NodeServicePolicies.OnUpdatePropertiesPolicy.QNAME,
                ContentModel.TYPE_CONTENT,
                new JavaBehaviour(
                        this,
                        "onUpdateProperties",
                        Behaviour.NotificationFrequency.TRANSACTION_COMMIT
                )
        );

        policyComponent.bindClassBehaviour(
                NodeServicePolicies.BeforeDeleteNodePolicy.QNAME,
                ContentModel.TYPE_CONTENT,
                new JavaBehaviour(
                        this,
                        "beforeDeleteNode",
                        Behaviour.NotificationFrequency.TRANSACTION_COMMIT
                )
        );

        LOGGER.info("🔥 UploadEventBehaviour INITIALIZED (Community 25.3)");
    }

    /* ============================================================
       ============ CORE FILTER: USER BINARY CHANGE ================
       ============================================================ */

    private boolean isUserBinaryChange(
            NodeRef nodeRef,
            Object beforeContent,
            Object afterContent) {

        if (nodeRef == null || !nodeService.exists(nodeRef)) return false;

        // Workspace store only
        if (!StoreRef.STORE_REF_WORKSPACE_SPACESSTORE
                .equals(nodeRef.getStoreRef())) {
            return false;
        }

        // Skip Alfresco SYSTEM user
        String user = AuthenticationUtil.getRunAsUser();
        if (AuthenticationUtil.SYSTEM_USER_NAME.equals(user)) {
            return false;
        }

        // Only cm:content
        if (!ContentModel.TYPE_CONTENT.equals(
                nodeService.getType(nodeRef))) {
            return false;
        }

        // Skip thumbnails & renditions
        if (nodeService.hasAspect(nodeRef, ContentModel.ASPECT_THUMBNAILED)
                || nodeService.hasAspect(nodeRef, ASPECT_RENDITION)) {
            return false;
        }

        // Extra safety: internal folders
        ChildAssociationRef parent = nodeService.getPrimaryParent(nodeRef);
        if (parent != null) {
            String parentName = parent.getQName().getLocalName();
            if ("renditions".equals(parentName)
                    || "thumbnails".equals(parentName)) {
                return false;
            }
        }

        // Binary must exist
        if (afterContent == null) return false;

        // Binary must have changed (upload / replace / new version)
        return beforeContent == null || !beforeContent.equals(afterContent);
    }

    /* ============================================================
       ================== Payload Builder =========================
       ============================================================ */

    private Map<String, Object> buildPayload(
            String eventType,
            NodeRef nodeRef) {

        Map<String, Object> payload = new HashMap<>();

        payload.put("schemaVersion", 1);
        payload.put("eventType", eventType);
        payload.put("nodeRef", nodeRef.toString());
        payload.put("storeRef", nodeRef.getStoreRef().toString());
        payload.put("timestamp", System.currentTimeMillis());

        if (!nodeService.exists(nodeRef)) {
            return payload;
        }

        Map<QName, Serializable> props =
                nodeService.getProperties(nodeRef);

        payload.put("name", props.get(ContentModel.PROP_NAME));
        payload.put("creator", props.get(ContentModel.PROP_CREATOR));
        payload.put("modifier", props.get(ContentModel.PROP_MODIFIER));
        payload.put("createdAt", props.get(ContentModel.PROP_CREATED));
        payload.put("modifiedAt", props.get(ContentModel.PROP_MODIFIED));
        payload.put("nodeType",
                nodeService.getType(nodeRef).toPrefixString());

        // Version info (important for embeddings)
        payload.put(
                "versionLabel",
                nodeService.getProperty(
                        nodeRef,
                        ContentModel.PROP_VERSION_LABEL)
        );

        ContentData contentData =
                (ContentData) props.get(ContentModel.PROP_CONTENT);

        if (contentData != null) {
            payload.put("mimeType", contentData.getMimetype());
            payload.put("size", contentData.getSize());
            payload.put("encoding", contentData.getEncoding());
        }

        try {
            ChildAssociationRef parentAssoc =
                    nodeService.getPrimaryParent(nodeRef);

            if (parentAssoc != null) {
                payload.put(
                        "parentNodeRef",
                        parentAssoc.getParentRef().toString()
                );
            }

            List<FileInfo> pathInfos =
                    fileFolderService.getNamePath(null, nodeRef);

            List<String> path = new ArrayList<>();
            for (FileInfo fi : pathInfos) {
                path.add(fi.getName());
            }

            payload.put("path", "/" + String.join("/", path));

        } catch (Exception e) {
            LOGGER.warn("Path resolution failed for " + nodeRef, e);
        }

        return payload;
    }

    /* ============================================================
       ================= Update Handler ===========================
       ============================================================ */

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void onUpdateProperties(
            NodeRef nodeRef,
            Map before,
            Map after) {

        Object beforeContent =
                before.get(ContentModel.PROP_CONTENT);

        Object afterContent =
                after.get(ContentModel.PROP_CONTENT);

        /* ---------- USER BINARY CHANGE ---------- */
        if (isUserBinaryChange(nodeRef, beforeContent, afterContent)) {

            Set<NodeRef> processed =
                    (Set<NodeRef>) AlfrescoTransactionSupport
                            .getResource(TX_PROCESSED_BINARY);

            if (processed == null) {
                processed = new HashSet<>();
                AlfrescoTransactionSupport
                        .bindResource(TX_PROCESSED_BINARY, processed);
            }

            if (processed.add(nodeRef)) {
                LOGGER.info("BINARY_CHANGED: " + nodeRef);
                publisher.publish(
                        "BINARY_CHANGED",
                        buildPayload("BINARY_CHANGED", nodeRef)
                );
            }
            return;
        }

        /* ---------- METADATA / AUDIT ---------- */
        Set<QName> changed = new HashSet<>();

        for (Object key : after.keySet()) {
            QName q = (QName) key;
            if (!Objects.equals(before.get(q), after.get(q))) {
                changed.add(q);
            }
        }

        if (changed.isEmpty()) return;

        String type =
                changed.stream().allMatch(AUDIT_PROPS::contains)
                        ? "AUDIT_UPDATED"
                        : "METADATA_CHANGED";

        LOGGER.info(type + ": " + nodeRef);
        publisher.publish(
                type,
                buildPayload(type, nodeRef)
        );
    }

    /* ============================================================
       ================= Delete Handler ===========================
       ============================================================ */

    @Override
    public void beforeDeleteNode(NodeRef nodeRef) {

        String user = AuthenticationUtil.getRunAsUser();
        if (AuthenticationUtil.SYSTEM_USER_NAME.equals(user)) {
            return;
        }

        LOGGER.info("NODE_DELETED: " + nodeRef);
        publisher.publish(
                "NODE_DELETED",
                buildPayload("NODE_DELETED", nodeRef)
        );
    }
}
