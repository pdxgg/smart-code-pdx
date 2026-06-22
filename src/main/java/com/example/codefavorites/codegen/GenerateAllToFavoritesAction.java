package com.example.codefavorites.codegen;

import com.example.codefavorites.CodeFavoritesService;
import com.example.codefavorites.CodeFavoritesTexts;
import com.example.codefavorites.FavoriteSnippet;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class GenerateAllToFavoritesAction extends AnAction {
    private static final CodeGenerationType[] GENERATION_ORDER = {
            CodeGenerationType.ENTITY,
            CodeGenerationType.CONTROLLER,
            CodeGenerationType.SERVICE,
            CodeGenerationType.SERVICE_IMPL,
            CodeGenerationType.MAPPER,
            CodeGenerationType.MAPPER_XML
    };

    @Override
    public void update(@NotNull AnActionEvent event) {
        Project project = event.getProject();
        Editor editor = event.getData(CommonDataKeys.EDITOR);
        event.getPresentation().setEnabledAndVisible(project != null && editor != null);
        event.getPresentation().setDescription("框选完整 CREATE TABLE 建表语句后生成全部代码，并置顶到派大星助手收藏夹。");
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
            CodeFavoritesService service = CodeFavoritesService.getInstance(project);
            String basePackage = service.getGeneratorBasePackage();
            long now = Instant.now().toEpochMilli();

            List<FavoriteSnippet> snippets = new ArrayList<>();
            for (CodeGenerationType type : GENERATION_ORDER) {
                String generatedCode = MyBatisPlusCodeGenerator.generate(table, type, basePackage);
                String fileName = MyBatisPlusCodeGenerator.generatedFileName(table, type);
                snippets.add(new FavoriteSnippet(
                        UUID.randomUUID().toString(),
                        generatedCode,
                        fileName,
                        0,
                        0,
                        now
                ));
            }

            service.addSnippetsToTop(snippets);
            CodeGenerationNotifier.notifySuccess(project, table.getClassName() + " 相关代码已生成并置顶到收藏夹。");
        } catch (SqlParseException exception) {
            Messages.showWarningDialog(project, exception.getMessage(), CodeFavoritesTexts.PLUGIN_NAME);
        } catch (RuntimeException exception) {
            Messages.showErrorDialog(project, "代码生成失败：" + exception.getMessage(), CodeFavoritesTexts.PLUGIN_NAME);
        }
    }
}
