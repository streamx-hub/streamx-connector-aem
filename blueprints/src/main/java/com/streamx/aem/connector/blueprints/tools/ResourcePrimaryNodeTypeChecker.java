package com.streamx.aem.connector.blueprints.tools;

import com.day.cq.dam.api.DamConstants;
import com.day.cq.wcm.api.NameConstants;
import com.drew.lang.annotations.NotNull;
import com.streamx.sling.connector.ResourceInfo;
import java.util.Objects;
import javax.jcr.Session;
import javax.jcr.nodetype.NodeType;
import javax.jcr.nodetype.NodeTypeManager;
import org.apache.jackrabbit.JcrConstants;
import org.apache.sling.api.resource.Resource;
import org.apache.sling.api.resource.ResourceResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ResourcePrimaryNodeTypeChecker {

  private static final Logger LOG = LoggerFactory.getLogger(ResourcePrimaryNodeTypeChecker.class);

  private ResourcePrimaryNodeTypeChecker() {
    // no instances
  }

  public static boolean isAsset(ResourceInfo resource, ResourceResolver resourceResolver) {
    return hasPrimaryNodeType(resource, DamConstants.NT_DAM_ASSET, resourceResolver, true);
  }

  public static boolean isPage(ResourceInfo resource, ResourceResolver resourceResolver) {
    boolean isPage = hasPrimaryNodeType(resource, NameConstants.NT_PAGE, resourceResolver, false);
    LOG.trace(
        "Is {} a page? Answer: {}",
        resource.getPath(), isPage
    );
    return isPage;
  }

  public static boolean isXF(ResourceInfo resource, ResourceResolver resourceResolver) {
    boolean isPage = isPage(resource, resourceResolver);
    boolean isXFPath = isXFPath(resource.getPath());
    boolean isXF = isPage && isXFPath;
    LOG.trace(
        "Is {} an XF? Answer: {}. Is Page: {}. Is XF path: {}",
        resource.getPath(), isXF, isPage, isXFPath
    );
    return isXF;
  }

  public static boolean isXFPath(String resourcePath) {
    return resourcePath.startsWith("/content/experience-fragments");
  }

  private static boolean hasPrimaryNodeType(
      ResourceInfo resourceInfo,
      @NotNull String expectedPrimaryNodeType,
      ResourceResolver resourceResolver,
      boolean resolveMissingType
  ) {
    String actualPrimaryNodeType = resourceInfo.getProperty(JcrConstants.JCR_PRIMARYTYPE);
    if (actualPrimaryNodeType == null && resolveMissingType) {
      Resource resource = resourceResolver.getResource(resourceInfo.getPath());
      if (resource != null) {
        actualPrimaryNodeType = resource.getValueMap().get(JcrConstants.JCR_PRIMARYTYPE, String.class);
      }
    }
    if (actualPrimaryNodeType == null) {
      return false;
    }
    if (expectedPrimaryNodeType.equals(actualPrimaryNodeType)) {
      return true;
    }
    try {
      Session session = Objects.requireNonNull(resourceResolver.adaptTo(Session.class));
      NodeTypeManager nodeTypeManager = session.getWorkspace().getNodeTypeManager();
      NodeType nodeType = nodeTypeManager.getNodeType(expectedPrimaryNodeType);
      return nodeType.isNodeType(actualPrimaryNodeType);
    } catch (Exception exception) {
      LOG.error("Failed to verify if {} is a {}", resourceInfo, expectedPrimaryNodeType, exception);
      return false;
    }
  }
}
