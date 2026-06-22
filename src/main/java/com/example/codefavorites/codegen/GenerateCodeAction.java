package com.example.codefavorites.codegen;

import com.example.codefavorites.CodeFavoritesTexts;
import com.example.codefavorites.CodeFavoritesService;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.ide.CopyPasteManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import org.jetbrains.annotations.NotNull;

import java.awt.datatransfer.StringSelection;

public abstract class GenerateCodeAction extends AnAction {
    private final CodeGenerationType type;

    protected GenerateCodeAction(CodeGenerationType type) {
        this.type = type;
    }

    @Override
    public void update(@NotNull AnActionEvent event) {
        Project project = event.getProject();
        Editor editor = event.getData(CommonDataKeys.EDITOR);
        event.getPresentation().setEnabledAndVisible(project != null && editor != null);
        event.getPresentation().setDescription("框选完整 CREATE TABLE 建表语句后生成 " + type.getMenuText() + "，并复制到粘贴板。");
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent event) {
        Project project = event.getProject();
        Editor editor = event.getData(CommonDataKeys.EDITOR);
        if (project == null || editor == null) {
            return;
        }

        String selectedText = editor.getSelectionModel().getSelectedText();
        if (selectedText == null || selectedText.isBlank()) {
            Messages.showWarningDialog(project, "请先框选一条 CREATE TABLE 建表语句。", CodeFavoritesTexts.PLUGIN_NAME);
            return;
        }

        try {
            SqlTableDefinition table = CreateTableSqlParser.parse(selectedText);
            String basePackage = CodeFavoritesService.getInstance(project).getGeneratorBasePackage();
            String generatedCode = MyBatisPlusCodeGenerator.generate(table, type, basePackage);
            CopyPasteManager.getInstance().setContents(new StringSelection(generatedCode));

            String generatedName = MyBatisPlusCodeGenerator.generatedName(table, type);
            CodeGenerationNotifier.notifySuccess(project, generatedName + " 生成完成，已复制至粘贴板。");
        } catch (SqlParseException exception) {
            Messages.showWarningDialog(project, exception.getMessage(), CodeFavoritesTexts.PLUGIN_NAME);
        } catch (RuntimeException exception) {
            Messages.showErrorDialog(project, "代码生成失败：" + exception.getMessage(), CodeFavoritesTexts.PLUGIN_NAME);
        }
    }
}
