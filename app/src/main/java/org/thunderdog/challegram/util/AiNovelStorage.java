/*
 * This file is a part of Telegram X
 * Copyright © 2014 (tgx-android@pm.me)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 *
 * File created on 08/12/2026
 *
 * Inkgram: local storage for generated AI novels.
 */
package org.thunderdog.challegram.util;

import androidx.annotation.Nullable;

import org.json.JSONObject;
import org.thunderdog.challegram.Log;
import org.thunderdog.challegram.tool.UI;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.Charset;

import me.vkryl.core.StringUtils;

/**
 * Stores the latest generated novel for each chat in the app's private files directory.
 */
public final class AiNovelStorage {
  private static final String DIRECTORY = "ai_novels";
  private static final Charset UTF_8 = Charset.forName("UTF-8");

  private AiNovelStorage () { }

  public static final class Novel {
    public final int accountId;
    public final long chatId;
    public final String chatTitle;
    public final String title;
    public final String body;
    public final long createdAt;
    public final int messageCount;

    public Novel (
      int accountId,
      long chatId,
      String chatTitle,
      String title,
      String body,
      long createdAt,
      int messageCount
    ) {
      this.accountId = accountId;
      this.chatId = chatId;
      this.chatTitle = chatTitle;
      this.title = title;
      this.body = body;
      this.createdAt = createdAt;
      this.messageCount = messageCount;
    }
  }

  private static File directory () {
    File dir = new File(UI.getContext().getFilesDir(), DIRECTORY);
    if (!dir.exists() && !dir.mkdirs()) {
      Log.e("Unable to create AI novel directory: %s", dir.getAbsolutePath());
    }
    return dir;
  }

  private static File fileForChat (int accountId, long chatId) {
    return new File(directory(), "chat_" + accountId + "_" + chatId + ".json");
  }

  public static boolean save (Novel novel) {
    File target = fileForChat(novel.accountId, novel.chatId);
    File temp = new File(target.getParentFile(), target.getName() + ".tmp");
    try {
      JSONObject json = new JSONObject();
      json.put("version", 1);
      json.put("accountId", novel.accountId);
      json.put("chatId", novel.chatId);
      json.put("chatTitle", novel.chatTitle);
      json.put("title", novel.title);
      json.put("body", novel.body);
      json.put("createdAt", novel.createdAt);
      json.put("messageCount", novel.messageCount);

      try (Writer writer = new OutputStreamWriter(new FileOutputStream(temp), UTF_8)) {
        writer.write(json.toString());
      }
      if (target.exists() && !target.delete()) {
        Log.e("Unable to replace AI novel file: %s", target.getAbsolutePath());
      }
      if (!temp.renameTo(target)) {
        Log.e("Unable to move AI novel file into place: %s", target.getAbsolutePath());
        return false;
      }
      return true;
    } catch (Throwable t) {
      Log.e("Unable to save AI novel", t);
      //noinspection ResultOfMethodCallIgnored
      temp.delete();
      return false;
    }
  }

  public static @Nullable Novel load (int accountId, long chatId) {
    File file = fileForChat(accountId, chatId);
    if (!file.exists()) {
      return null;
    }
    try (InputStreamReader reader = new InputStreamReader(new FileInputStream(file), UTF_8)) {
      StringBuilder builder = new StringBuilder();
      char[] buffer = new char[4096];
      int read;
      while ((read = reader.read(buffer)) != -1) {
        builder.append(buffer, 0, read);
      }
      JSONObject json = new JSONObject(builder.toString());
      String title = json.optString("title", "");
      String body = json.optString("body", "");
      if (StringUtils.isEmptyOrBlank(body)) {
        return null;
      }
      return new Novel(
        json.optInt("accountId", accountId),
        json.optLong("chatId", chatId),
        json.optString("chatTitle", ""),
        title,
        body,
        json.optLong("createdAt", 0L),
        json.optInt("messageCount", 0)
      );
    } catch (Throwable t) {
      Log.e("Unable to load AI novel", t);
      return null;
    }
  }

  public static int clearAll () {
    File[] files = directory().listFiles(
      (dir, name) -> name.startsWith("chat_") && name.endsWith(".json")
    );
    int deleted = 0;
    if (files != null) {
      for (File file : files) {
        if (file.delete()) {
          deleted++;
        }
      }
    }
    return deleted;
  }
}
