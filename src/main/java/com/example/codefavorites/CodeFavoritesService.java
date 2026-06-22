package com.example.codefavorites;

import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.Service;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.Objects;

@Service(Service.Level.PROJECT)
@State(name = "CodeFavorites", storages = @Storage("codeFavorites.xml"))
public final class CodeFavoritesService implements PersistentStateComponent<CodeFavoritesService.FavoritesState> {
    public static final String DEFAULT_GENERATOR_BASE_PACKAGE = "com.example.demo";
    public static final int DEFAULT_TRANSLATION_TIMEOUT_MILLIS = 4000;

    private final Project project;
    private FavoritesState state = new FavoritesState();

    public CodeFavoritesService(Project project) {
        this.project = project;
    }

    public static CodeFavoritesService getInstance(Project project) {
        return project.getService(CodeFavoritesService.class);
    }

    @Override
    public @Nullable FavoritesState getState() {
        return state;
    }

    @Override
    public void loadState(@NotNull FavoritesState state) {
        this.state = state;
        if (this.state.snippets == null) {
            this.state.snippets = new ArrayList<>();
        }
        if (this.state.generatorBasePackage == null || this.state.generatorBasePackage.isBlank()) {
            this.state.generatorBasePackage = DEFAULT_GENERATOR_BASE_PACKAGE;
        }
        if (this.state.translationTimeoutMillis <= 0) {
            this.state.translationTimeoutMillis = DEFAULT_TRANSLATION_TIMEOUT_MILLIS;
        }
        if (this.state.translationProfiles == null) {
            this.state.translationProfiles = new ArrayList<>();
        }
        migrateLegacyTranslationSettings();
        ensureDefaultTranslationProfile();
    }

    public List<FavoriteSnippet> getSnippets() {
        return Collections.unmodifiableList(state.snippets);
    }

    public FavoritesState createExportSnapshot() {
        ensureStateReady();
        FavoritesState snapshot = new FavoritesState();
        snapshot.generatorBasePackage = getGeneratorBasePackage();
        snapshot.remoteTranslationEnabled = state.remoteTranslationEnabled;
        snapshot.tencentSecretId = normalize(state.tencentSecretId);
        snapshot.tencentSecretKey = normalize(state.tencentSecretKey);
        snapshot.youdaoAppId = normalize(state.youdaoAppId);
        snapshot.youdaoAppSecret = normalize(state.youdaoAppSecret);
        snapshot.translationTimeoutMillis = getTranslationTimeoutMillis();
        snapshot.activeTranslationProfileId = normalize(state.activeTranslationProfileId);

        snapshot.snippets = new ArrayList<>();
        for (FavoriteSnippet snippet : state.snippets) {
            snapshot.snippets.add(copySnippet(snippet));
        }

        snapshot.translationProfiles = new ArrayList<>();
        for (TranslationProfile profile : state.translationProfiles) {
            snapshot.translationProfiles.add(profile.copy());
        }
        return snapshot;
    }

    public void importSnapshot(FavoritesState importedState) {
        loadState(importedState == null ? new FavoritesState() : importedState);
        notifyChanged();
    }

    public void addSnippet(FavoriteSnippet snippet) {
        state.snippets.add(0, snippet);
        notifyChanged();
    }

    public void addSnippetsToTop(List<FavoriteSnippet> snippets) {
        state.snippets.addAll(0, snippets);
        notifyChanged();
    }

    public void removeSnippet(String id) {
        state.snippets.removeIf(snippet -> Objects.equals(snippet.id, id));
        notifyChanged();
    }

    public void clear() {
        state.snippets.clear();
        notifyChanged();
    }

    public String getGeneratorBasePackage() {
        if (state.generatorBasePackage == null || state.generatorBasePackage.isBlank()) {
            return DEFAULT_GENERATOR_BASE_PACKAGE;
        }
        return state.generatorBasePackage;
    }

    public void setGeneratorBasePackage(String generatorBasePackage) {
        String normalized = generatorBasePackage == null ? "" : generatorBasePackage.trim();
        state.generatorBasePackage = normalized.isBlank() ? DEFAULT_GENERATOR_BASE_PACKAGE : normalized;
        notifyChanged();
    }

    public boolean isRemoteTranslationEnabled() {
        return getActiveTranslationProfile().remoteTranslationEnabled;
    }

    public void setRemoteTranslationEnabled(boolean remoteTranslationEnabled) {
        getActiveTranslationProfile().remoteTranslationEnabled = remoteTranslationEnabled;
    }

    public String getTencentSecretId() {
        return normalize(getActiveTranslationProfile().tencentSecretId);
    }

    public String getTencentSecretKey() {
        return normalize(getActiveTranslationProfile().tencentSecretKey);
    }

    public void setTencentCredentials(String secretId, String secretKey) {
        TranslationProfile profile = getActiveTranslationProfile();
        profile.tencentSecretId = normalize(secretId);
        profile.tencentSecretKey = normalize(secretKey);
    }

    public boolean hasTencentCredentials() {
        return !getTencentSecretId().isBlank() && !getTencentSecretKey().isBlank();
    }

    public String getYoudaoAppId() {
        return normalize(getActiveTranslationProfile().youdaoAppId);
    }

    public String getYoudaoAppSecret() {
        return normalize(getActiveTranslationProfile().youdaoAppSecret);
    }

    public void setYoudaoCredentials(String appId, String appSecret) {
        TranslationProfile profile = getActiveTranslationProfile();
        profile.youdaoAppId = normalize(appId);
        profile.youdaoAppSecret = normalize(appSecret);
    }

    public boolean hasYoudaoCredentials() {
        return !getYoudaoAppId().isBlank() && !getYoudaoAppSecret().isBlank();
    }

    public int getTranslationTimeoutMillis() {
        return state.translationTimeoutMillis <= 0 ? DEFAULT_TRANSLATION_TIMEOUT_MILLIS : state.translationTimeoutMillis;
    }

    public void saveTranslationSettings(
            boolean remoteTranslationEnabled,
            String tencentSecretId,
            String tencentSecretKey,
            String youdaoAppId,
            String youdaoAppSecret
    ) {
        setRemoteTranslationEnabled(remoteTranslationEnabled);
        setTencentCredentials(tencentSecretId, tencentSecretKey);
        setYoudaoCredentials(youdaoAppId, youdaoAppSecret);
        notifyChanged();
    }

    public List<TranslationProfile> getTranslationProfiles() {
        ensureDefaultTranslationProfile();
        return Collections.unmodifiableList(state.translationProfiles);
    }

    public TranslationProfile getActiveTranslationProfile() {
        ensureDefaultTranslationProfile();
        for (TranslationProfile profile : state.translationProfiles) {
            if (Objects.equals(profile.id, state.activeTranslationProfileId)) {
                return profile;
            }
        }
        TranslationProfile firstProfile = state.translationProfiles.get(0);
        state.activeTranslationProfileId = firstProfile.id;
        return firstProfile;
    }

    public void setActiveTranslationProfileId(String profileId) {
        for (TranslationProfile profile : state.translationProfiles) {
            if (Objects.equals(profile.id, profileId)) {
                state.activeTranslationProfileId = profile.id;
                notifyChanged();
                return;
            }
        }
    }

    public TranslationProfile createTranslationProfile() {
        TranslationProfile profile = new TranslationProfile();
        profile.id = UUID.randomUUID().toString();
        profile.name = "新环境";
        state.translationProfiles.add(profile);
        state.activeTranslationProfileId = profile.id;
        notifyChanged();
        return profile;
    }

    public void saveTranslationProfile(TranslationProfile updatedProfile) {
        ensureDefaultTranslationProfile();
        updatedProfile.normalize();
        for (int i = 0; i < state.translationProfiles.size(); i++) {
            if (Objects.equals(state.translationProfiles.get(i).id, updatedProfile.id)) {
                state.translationProfiles.set(i, updatedProfile.copy());
                state.activeTranslationProfileId = updatedProfile.id;
                notifyChanged();
                return;
            }
        }
        state.translationProfiles.add(updatedProfile.copy());
        state.activeTranslationProfileId = updatedProfile.id;
        notifyChanged();
    }

    public void deleteTranslationProfile(String profileId) {
        if (state.translationProfiles.size() <= 1) {
            TranslationProfile profile = getActiveTranslationProfile();
            profile.remoteTranslationEnabled = true;
            profile.tencentSecretId = "";
            profile.tencentSecretKey = "";
            profile.youdaoAppId = "";
            profile.youdaoAppSecret = "";
            notifyChanged();
            return;
        }
        state.translationProfiles.removeIf(profile -> Objects.equals(profile.id, profileId));
        if (Objects.equals(state.activeTranslationProfileId, profileId)) {
            state.activeTranslationProfileId = state.translationProfiles.get(0).id;
        }
        notifyChanged();
    }

    private void migrateLegacyTranslationSettings() {
        if (!state.translationProfiles.isEmpty()) {
            return;
        }
        if (normalize(state.tencentSecretId).isBlank()
                && normalize(state.tencentSecretKey).isBlank()
                && normalize(state.youdaoAppId).isBlank()
                && normalize(state.youdaoAppSecret).isBlank()) {
            return;
        }
        TranslationProfile legacyProfile = new TranslationProfile();
        legacyProfile.id = "legacy-default";
        legacyProfile.name = "默认环境";
        legacyProfile.remoteTranslationEnabled = state.remoteTranslationEnabled;
        legacyProfile.tencentSecretId = normalize(state.tencentSecretId);
        legacyProfile.tencentSecretKey = normalize(state.tencentSecretKey);
        legacyProfile.youdaoAppId = normalize(state.youdaoAppId);
        legacyProfile.youdaoAppSecret = normalize(state.youdaoAppSecret);
        legacyProfile.normalize();
        state.translationProfiles.add(legacyProfile);
        state.activeTranslationProfileId = legacyProfile.id;
    }

    private void ensureDefaultTranslationProfile() {
        if (state.translationProfiles == null) {
            state.translationProfiles = new ArrayList<>();
        }
        state.translationProfiles.removeIf(profile -> profile == null);
        if (state.translationProfiles.isEmpty()) {
            TranslationProfile defaultProfile = new TranslationProfile();
            defaultProfile.id = "default";
            defaultProfile.name = "默认环境";
            state.translationProfiles.add(defaultProfile);
            state.activeTranslationProfileId = defaultProfile.id;
            return;
        }
        for (TranslationProfile profile : state.translationProfiles) {
            profile.normalize();
        }
        if (state.activeTranslationProfileId == null || state.activeTranslationProfileId.isBlank()) {
            state.activeTranslationProfileId = state.translationProfiles.get(0).id;
        }
    }

    private void ensureStateReady() {
        if (state.snippets == null) {
            state.snippets = new ArrayList<>();
        }
        if (state.translationProfiles == null) {
            state.translationProfiles = new ArrayList<>();
        }
        ensureDefaultTranslationProfile();
    }

    private FavoriteSnippet copySnippet(FavoriteSnippet snippet) {
        if (snippet == null) {
            return new FavoriteSnippet();
        }
        return new FavoriteSnippet(
                normalize(snippet.id),
                snippet.text == null ? "" : snippet.text,
                normalize(snippet.filePath),
                snippet.startLine,
                snippet.endLine,
                snippet.createdAtEpochMillis
        );
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private void notifyChanged() {
        project.getMessageBus().syncPublisher(CodeFavoritesListener.TOPIC).favoritesChanged();
    }

    public static class FavoritesState {
        public List<FavoriteSnippet> snippets = new ArrayList<>();
        public String generatorBasePackage = DEFAULT_GENERATOR_BASE_PACKAGE;
        public boolean remoteTranslationEnabled = true;
        public String tencentSecretId = "";
        public String tencentSecretKey = "";
        public String youdaoAppId = "";
        public String youdaoAppSecret = "";
        public int translationTimeoutMillis = DEFAULT_TRANSLATION_TIMEOUT_MILLIS;
        public List<TranslationProfile> translationProfiles = new ArrayList<>();
        public String activeTranslationProfileId = "";
    }

    public static class TranslationProfile {
        public String id = UUID.randomUUID().toString();
        public String name = "默认环境";
        public boolean remoteTranslationEnabled = true;
        public String tencentSecretId = "";
        public String tencentSecretKey = "";
        public String youdaoAppId = "";
        public String youdaoAppSecret = "";

        public TranslationProfile copy() {
            TranslationProfile profile = new TranslationProfile();
            profile.id = normalizeProfileValue(id).isBlank() ? UUID.randomUUID().toString() : normalizeProfileValue(id);
            profile.name = normalizeProfileValue(name).isBlank() ? "默认环境" : normalizeProfileValue(name);
            profile.remoteTranslationEnabled = remoteTranslationEnabled;
            profile.tencentSecretId = normalizeProfileValue(tencentSecretId);
            profile.tencentSecretKey = normalizeProfileValue(tencentSecretKey);
            profile.youdaoAppId = normalizeProfileValue(youdaoAppId);
            profile.youdaoAppSecret = normalizeProfileValue(youdaoAppSecret);
            return profile;
        }

        public void normalize() {
            if (id == null || id.isBlank()) {
                id = UUID.randomUUID().toString();
            } else {
                id = id.trim();
            }
            name = normalizeProfileValue(name).isBlank() ? "默认环境" : normalizeProfileValue(name);
            tencentSecretId = normalizeProfileValue(tencentSecretId);
            tencentSecretKey = normalizeProfileValue(tencentSecretKey);
            youdaoAppId = normalizeProfileValue(youdaoAppId);
            youdaoAppSecret = normalizeProfileValue(youdaoAppSecret);
        }

        @Override
        public String toString() {
            return name == null || name.isBlank() ? "默认环境" : name;
        }

        private static String normalizeProfileValue(String value) {
            return value == null ? "" : value.trim();
        }
    }
}
