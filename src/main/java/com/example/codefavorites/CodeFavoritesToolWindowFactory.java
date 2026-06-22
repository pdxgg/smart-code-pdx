package com.example.codefavorites;

import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.wm.ToolWindow;
import com.intellij.openapi.wm.ToolWindowFactory;
import com.intellij.ui.content.Content;
import com.intellij.ui.content.ContentFactory;
import org.jetbrains.annotations.NotNull;

public class CodeFavoritesToolWindowFactory implements ToolWindowFactory, DumbAware {
    @Override
    public void createToolWindowContent(@NotNull Project project, @NotNull ToolWindow toolWindow) {
        toolWindow.setTitle(CodeFavoritesTexts.PLUGIN_NAME);
        CodeFavoritesPanel panel = new CodeFavoritesPanel(project);
        Content content = ContentFactory.getInstance().createContent(panel, CodeFavoritesTexts.PLUGIN_NAME, false);
        content.setDescription(CodeFavoritesTexts.USAGE_TUTORIAL);
        content.setDisposer(panel);
        toolWindow.getContentManager().addContent(content);
    }
}
