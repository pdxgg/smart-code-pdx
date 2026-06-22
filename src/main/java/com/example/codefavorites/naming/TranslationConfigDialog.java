package com.example.codefavorites.naming;

import com.example.codefavorites.CodeFavoritesService;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBCheckBox;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.JBUI;
import org.jetbrains.annotations.Nullable;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Objects;

public class TranslationConfigDialog extends DialogWrapper {
    private final CodeFavoritesService service;
    private final DefaultComboBoxModel<CodeFavoritesService.TranslationProfile> profileModel = new DefaultComboBoxModel<>();
    private final JComboBox<CodeFavoritesService.TranslationProfile> profileComboBox = new JComboBox<>(profileModel);
    private final JBTextField profileName = new JBTextField();
    private final JBCheckBox remoteTranslationEnabled = new JBCheckBox("启用远程翻译：腾讯优先，失败或超时后自动切换有道");
    private final JBTextField tencentSecretId = new JBTextField();
    private final JPasswordField tencentSecretKey = new JPasswordField();
    private final JBTextField youdaoAppId = new JBTextField();
    private final JPasswordField youdaoAppSecret = new JPasswordField();
    private final JLabel statusLabel = new JLabel("配置会保存到当前项目的插件配置中。");
    private boolean loading;

    public TranslationConfigDialog(@Nullable Project project) {
        super(project);
        this.service = project == null ? null : CodeFavoritesService.getInstance(project);
        setTitle("翻译配置");
        setOKButtonText("关闭");
        initProfiles();
        init();
    }

    @Override
    protected @Nullable JComponent createCenterPanel() {
        JPanel root = new JPanel(new BorderLayout(JBUI.scale(8), JBUI.scale(8)));
        root.setBorder(JBUI.Borders.empty(8));
        root.add(createProfileToolbar(), BorderLayout.NORTH);
        root.add(createForm(), BorderLayout.CENTER);
        root.add(createBottomBar(), BorderLayout.SOUTH);
        root.setPreferredSize(JBUI.size(680, 300));
        return root;
    }

    private JPanel createProfileToolbar() {
        profileComboBox.addActionListener(event -> {
            if (!loading) {
                loadSelectedProfile();
                activateSelectedProfile();
            }
        });

        JButton addButton = new JButton("新增环境");
        addButton.addActionListener(event -> addProfile());

        JButton saveButton = new JButton("保存当前环境");
        saveButton.addActionListener(event -> saveProfile());

        JButton deleteButton = new JButton("删除/清空");
        deleteButton.addActionListener(event -> deleteProfile());

        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, JBUI.scale(6), 0));
        panel.add(new JLabel("当前环境"));
        panel.add(profileComboBox);
        panel.add(addButton);
        panel.add(saveButton);
        panel.add(deleteButton);
        return panel;
    }

    private JPanel createForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(JBUI.Borders.compound(
                JBUI.Borders.customLine(JBColor.border(), 1),
                JBUI.Borders.empty(10)
        ));

        GridBagConstraints constraints = new GridBagConstraints();
        addRow(form, constraints, 0, "环境名称", profileName);

        constraints.gridx = 0;
        constraints.gridy = 1;
        constraints.gridwidth = 2;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1.0;
        constraints.insets = new Insets(0, 0, JBUI.scale(8), 0);
        form.add(remoteTranslationEnabled, constraints);

        addRow(form, constraints, 2, "腾讯 SecretId", tencentSecretId);
        addRow(form, constraints, 3, "腾讯 SecretKey", tencentSecretKey);
        addRow(form, constraints, 4, "有道应用ID", youdaoAppId);
        addRow(form, constraints, 5, "有道应用秘钥", youdaoAppSecret);
        return form;
    }

    private JPanel createBottomBar() {
        statusLabel.setForeground(JBColor.GRAY);
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(statusLabel, BorderLayout.CENTER);
        return panel;
    }

    private void addRow(JPanel form, GridBagConstraints constraints, int row, String label, JComponent field) {
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.gridwidth = 1;
        constraints.weightx = 0;
        constraints.fill = GridBagConstraints.NONE;
        constraints.anchor = GridBagConstraints.WEST;
        constraints.insets = new Insets(0, 0, JBUI.scale(8), JBUI.scale(8));
        form.add(new JLabel(label), constraints);

        constraints.gridx = 1;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, 0, JBUI.scale(8), 0);
        field.setMinimumSize(new Dimension(JBUI.scale(360), field.getPreferredSize().height));
        form.add(field, constraints);
    }

    private void initProfiles() {
        if (service == null) {
            return;
        }
        loading = true;
        profileModel.removeAllElements();
        for (CodeFavoritesService.TranslationProfile profile : service.getTranslationProfiles()) {
            profileModel.addElement(profile.copy());
        }
        selectProfile(service.getActiveTranslationProfile().id);
        loading = false;
        loadSelectedProfile();
    }

    private void addProfile() {
        CodeFavoritesService.TranslationProfile profile = service.createTranslationProfile().copy();
        profileModel.addElement(profile);
        profileComboBox.setSelectedItem(profile);
        loadSelectedProfile();
        statusLabel.setText("已新增环境，填写密钥后点击“保存当前环境”。");
    }

    private void saveProfile() {
        CodeFavoritesService.TranslationProfile selectedProfile = getSelectedProfile();
        if (selectedProfile == null) {
            return;
        }
        selectedProfile.name = profileName.getText();
        selectedProfile.remoteTranslationEnabled = remoteTranslationEnabled.isSelected();
        selectedProfile.tencentSecretId = tencentSecretId.getText();
        selectedProfile.tencentSecretKey = passwordText(tencentSecretKey);
        selectedProfile.youdaoAppId = youdaoAppId.getText();
        selectedProfile.youdaoAppSecret = passwordText(youdaoAppSecret);
        selectedProfile.normalize();
        service.saveTranslationProfile(selectedProfile);
        refreshProfiles(selectedProfile.id);
        statusLabel.setText("翻译环境已保存，并设置为当前环境。");
    }

    private void deleteProfile() {
        CodeFavoritesService.TranslationProfile selectedProfile = getSelectedProfile();
        if (selectedProfile == null) {
            return;
        }
        service.deleteTranslationProfile(selectedProfile.id);
        refreshProfiles(service.getActiveTranslationProfile().id);
        statusLabel.setText("环境已删除；如果只剩一个环境，则会清空该环境密钥。");
    }

    private void refreshProfiles(String selectedProfileId) {
        loading = true;
        profileModel.removeAllElements();
        for (CodeFavoritesService.TranslationProfile profile : service.getTranslationProfiles()) {
            profileModel.addElement(profile.copy());
        }
        selectProfile(selectedProfileId);
        loading = false;
        loadSelectedProfile();
    }

    private void selectProfile(String profileId) {
        for (int i = 0; i < profileModel.getSize(); i++) {
            CodeFavoritesService.TranslationProfile profile = profileModel.getElementAt(i);
            if (Objects.equals(profile.id, profileId)) {
                profileComboBox.setSelectedIndex(i);
                return;
            }
        }
        if (profileModel.getSize() > 0) {
            profileComboBox.setSelectedIndex(0);
        }
    }

    private void loadSelectedProfile() {
        CodeFavoritesService.TranslationProfile profile = getSelectedProfile();
        if (profile == null) {
            return;
        }
        profileName.setText(profile.name);
        remoteTranslationEnabled.setSelected(profile.remoteTranslationEnabled);
        tencentSecretId.setText(profile.tencentSecretId);
        tencentSecretKey.setText(profile.tencentSecretKey);
        youdaoAppId.setText(profile.youdaoAppId);
        youdaoAppSecret.setText(profile.youdaoAppSecret);
    }

    private void activateSelectedProfile() {
        CodeFavoritesService.TranslationProfile profile = getSelectedProfile();
        if (profile == null || service == null) {
            return;
        }
        service.setActiveTranslationProfileId(profile.id);
        statusLabel.setText("当前翻译环境已切换为：" + profile.name);
    }

    private CodeFavoritesService.TranslationProfile getSelectedProfile() {
        Object selected = profileComboBox.getSelectedItem();
        if (selected instanceof CodeFavoritesService.TranslationProfile profile) {
            return profile;
        }
        return null;
    }

    private String passwordText(JPasswordField field) {
        return new String(field.getPassword()).trim();
    }
}
