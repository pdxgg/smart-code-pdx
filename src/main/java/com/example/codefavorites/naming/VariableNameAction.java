package com.example.codefavorites.naming;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;

public class VariableNameAction extends AnAction {
    @Override
    public void update(@NotNull AnActionEvent event) {
        event.getPresentation().setDescription("输入变量中文含义，生成首字母小写的英文变量名，例如：创建时间 -> createTime。");
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent event) {
        Project project = event.getProject();
        Editor editor = event.getData(CommonDataKeys.EDITOR);
        String initialText = "";
        if (editor != null && editor.getSelectionModel().hasSelection()) {
            String selectedText = editor.getSelectionModel().getSelectedText();
            initialText = selectedText == null ? "" : selectedText;
        }
        new VariableNameDialog(project, editor, initialText).show();
    }
}
