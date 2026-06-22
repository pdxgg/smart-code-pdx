package com.example.codefavorites.config;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.util.ui.JBUI;
import org.jetbrains.annotations.Nullable;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;

public class ConfigPasswordDialog extends DialogWrapper {
    private final boolean confirmationRequired;
    private final JPasswordField passwordField = new JPasswordField();
    private final JPasswordField confirmPasswordField = new JPasswordField();
    private final JLabel errorLabel = new JLabel(" ");

    public ConfigPasswordDialog(@Nullable Project project, String title, boolean confirmationRequired) {
        super(project);
        this.confirmationRequired = confirmationRequired;
        setTitle(title);
        setOKButtonText("确认");
        setCancelButtonText("取消");
        init();
    }

    public char[] getPassword() {
        return passwordField.getPassword();
    }

    @Override
    protected @Nullable JComponent createCenterPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(JBUI.Borders.empty(8));

        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = 0;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(0, 0, JBUI.scale(8), JBUI.scale(8));
        panel.add(new JLabel("配置密码"), constraints);

        constraints.gridx = 1;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, 0, JBUI.scale(8), 0);
        panel.add(passwordField, constraints);

        if (confirmationRequired) {
            constraints.gridx = 0;
            constraints.gridy = 1;
            constraints.weightx = 0;
            constraints.fill = GridBagConstraints.NONE;
            constraints.insets = new Insets(0, 0, JBUI.scale(8), JBUI.scale(8));
            panel.add(new JLabel("确认密码"), constraints);

            constraints.gridx = 1;
            constraints.weightx = 1.0;
            constraints.fill = GridBagConstraints.HORIZONTAL;
            constraints.insets = new Insets(0, 0, JBUI.scale(8), 0);
            panel.add(confirmPasswordField, constraints);
        }

        constraints.gridx = 0;
        constraints.gridy = confirmationRequired ? 2 : 1;
        constraints.gridwidth = 2;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, 0, 0, 0);
        panel.add(errorLabel, constraints);

        panel.setPreferredSize(JBUI.size(360, confirmationRequired ? 120 : 86));
        return panel;
    }

    @Override
    public @Nullable JComponent getPreferredFocusedComponent() {
        return passwordField;
    }

    @Override
    protected void doOKAction() {
        char[] password = passwordField.getPassword();
        if (password.length < 6) {
            errorLabel.setText("密码至少需要 6 位。");
            return;
        }
        if (confirmationRequired && !Arrays.equals(password, confirmPasswordField.getPassword())) {
            errorLabel.setText("两次输入的密码不一致。");
            return;
        }
        super.doOKAction();
    }
}
