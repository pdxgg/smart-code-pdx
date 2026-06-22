package com.example.codefavorites;

import com.intellij.util.messages.Topic;

public interface CodeFavoritesListener {
    Topic<CodeFavoritesListener> TOPIC = Topic.create("派大星助手收藏已变更", CodeFavoritesListener.class);

    void favoritesChanged();
}
