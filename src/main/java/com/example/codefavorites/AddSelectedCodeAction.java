package com.example.codefavorites;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.SelectionModel;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.UUID;

public class AddSelectedCodeAction extends AnAction {
    @Override
    public void update(@NotNull AnActionEvent event) {
        Project project = event.getProject();
        Editor editor = event.getData(CommonDataKeys.EDITOR);
        boolean hasSelection = editor != null && editor.getSelectionModel().hasSelection();
        event.getPresentation().setEnabledAndVisible(project != null && hasSelection);
        event.getPresentation().setText(CodeFavoritesTexts.ADD_ACTION_TEXT);
        event.getPresentation().setDescription(CodeFavoritesTexts.USAGE_TUTORIAL);
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent event) {
        Project project = event.getProject();
        Editor editor = event.getData(CommonDataKeys.EDITOR);
        if (project == null || editor == null) {
            return;
        }

        SelectionModel selectionModel = editor.getSelectionModel();
        String selectedText = selectionModel.getSelectedText();
        if (selectedText == null || selectedText.isBlank()) {
            Messages.showWarningDialog(project, "请先选中一段代码，再添加收藏。", CodeFavoritesTexts.PLUGIN_NAME);
            return;
        }

        Document document = editor.getDocument();
        int startLine = document.getLineNumber(selectionModel.getSelectionStart()) + 1;
        int endLine = document.getLineNumber(selectionModel.getSelectionEnd()) + 1;

        VirtualFile virtualFile = event.getData(CommonDataKeys.VIRTUAL_FILE);
        String filePath = virtualFile == null ? "" : virtualFile.getPath();

        FavoriteSnippet snippet = new FavoriteSnippet(
                UUID.randomUUID().toString(),
                selectedText,
                filePath,
                startLine,
                endLine,
                Instant.now().toEpochMilli()
        );

        CodeFavoritesService.getInstance(project).addSnippet(snippet);
    }
}
